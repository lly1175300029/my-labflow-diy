package com.mylabflow.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.mylabflow.common.BusinessException;
import com.mylabflow.common.PageResult;
import com.mylabflow.common.TimeProvider;
import com.mylabflow.dto.AuditRequest;
import com.mylabflow.dto.CancelRequest;
import com.mylabflow.dto.ReservationAddRequest;
import com.mylabflow.entity.FixedSchedule;
import com.mylabflow.entity.Lab;
import com.mylabflow.entity.Reservation;
import com.mylabflow.entity.User;
import com.mylabflow.mapper.FixedScheduleMapper;
import com.mylabflow.mapper.LabMapper;
import com.mylabflow.mapper.ReservationMapper;
import com.mylabflow.mapper.UserMapper;
import com.mylabflow.vo.AvailabilityVO;
import com.mylabflow.vo.ReservationVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ReservationService {

    private final ReservationMapper reservationMapper;
    private final LabMapper labMapper;
    private final UserMapper userMapper;
    private final FixedScheduleMapper fixedScheduleMapper;
    private final TimeProvider timeProvider;

    @Transactional
    public ReservationVO add(Long userId, ReservationAddRequest request) {
        LocalTime start = normalize(request.getStartTime());
        LocalTime end = normalize(request.getEndTime());

        Lab lab = labMapper.selectByIdForUpdate(request.getLabId());
        if (lab == null) {
            throw new BusinessException(404, "机房不存在");
        }
        validateOpenAndTime(lab, request.getReserveDate(), start, end);
        if (lab.getStatus() == null || lab.getStatus() != 1) {
            throw new BusinessException(400, "该机房暂未开放，无法预约");
        }
        if (request.getPeopleNum() == null || request.getPeopleNum() < 1) {
            throw new BusinessException(400, "预约人数至少为 1 人");
        }
        if (request.getPeopleNum() > lab.getCapacity()) {
            throw new BusinessException(400, "预约人数不能超过机房容量（" + lab.getCapacity() + " 人）");
        }

        String purpose = request.getPurpose() == null ? "" : request.getPurpose().trim();
        if (!StringUtils.hasText(purpose)) {
            throw new BusinessException(400, "请填写预约用途");
        }
        if (purpose.length() > 200) {
            throw new BusinessException(400, "预约用途不能超过 200 个字符");
        }

        ensureNoBookingConflict(lab.getId(), request.getReserveDate(), start, end, null);

        Reservation reservation = new Reservation();
        reservation.setLabId(lab.getId());
        reservation.setUserId(userId);
        reservation.setReserveDate(request.getReserveDate());
        reservation.setStartTime(start);
        reservation.setEndTime(end);
        reservation.setPeopleNum(request.getPeopleNum());
        reservation.setPurpose(purpose);
        reservation.setAuditStatus(0);
        reservation.setAuditMsg(null);
        reservation.setCreateTime(timeProvider.now());
        reservation.setAuditTime(null);
        reservationMapper.insert(reservation);

        return toVO(reservation, userMapper.selectById(userId), lab);
    }

    public List<ReservationVO> my(Long userId) {
        List<Reservation> rows = reservationMapper.selectList(new LambdaQueryWrapper<Reservation>()
                .eq(Reservation::getUserId, userId)
                .orderByDesc(Reservation::getCreateTime)
                .orderByDesc(Reservation::getId));
        return toVOs(rows);
    }

    @Transactional
    public ReservationVO cancel(Long userId, CancelRequest request) {
        Reservation reservation = reservationMapper.selectById(request.getId());
        if (reservation == null || !Objects.equals(reservation.getUserId(), userId)) {
            throw new BusinessException(404, "预约不存在");
        }
        if (reservation.getAuditStatus() == null || reservation.getAuditStatus() != 0) {
            throw new BusinessException(409, "仅待审核的预约可以取消");
        }

        int rows = reservationMapper.update(null, new LambdaUpdateWrapper<Reservation>()
                .eq(Reservation::getId, reservation.getId())
                .eq(Reservation::getUserId, userId)
                .eq(Reservation::getAuditStatus, 0)
                .set(Reservation::getAuditStatus, 3)
                .set(Reservation::getAuditTime, timeProvider.now()));
        if (rows == 0) {
            throw new BusinessException(409, "预约状态已变化，请刷新后重试");
        }
        return toVOs(List.of(reservationMapper.selectById(reservation.getId()))).get(0);
    }

    @Transactional
    public ReservationVO audit(AuditRequest request) {
        Reservation snapshot = requireReservation(request.getId());
        Lab lab = labMapper.selectByIdForUpdate(snapshot.getLabId());
        if (lab == null) {
            throw new BusinessException(404, "机房不存在");
        }
        Reservation reservation = requireReservation(request.getId());
        if (reservation.getAuditStatus() == null || reservation.getAuditStatus() != 0) {
            throw new BusinessException(409, "仅待审核的预约可以审核");
        }
        Integer auditStatus = request.getAuditStatus();
        if (auditStatus == null || (auditStatus != 1 && auditStatus != 2)) {
            throw new BusinessException(400, "审核结果只能为通过或驳回");
        }

        String auditMsg = null;
        if (auditStatus == 1) {
            if (lab.getStatus() == null || lab.getStatus() != 1) {
                throw new BusinessException(409, "机房当前已禁用，无法通过该预约");
            }
            if (reservation.getStartTime().isBefore(lab.getOpenStart())
                    || reservation.getEndTime().isAfter(lab.getOpenEnd())) {
                throw new BusinessException(409, "预约时段已不在机房开放时间内，无法通过");
            }
            if (reservation.getPeopleNum() > lab.getCapacity()) {
                throw new BusinessException(409, "预约人数已超过机房当前容量，无法通过");
            }
            ensureNoBookingConflict(reservation.getLabId(), reservation.getReserveDate(),
                    reservation.getStartTime(), reservation.getEndTime(), reservation.getId());
        } else {
            auditMsg = request.getAuditMsg() == null ? "" : request.getAuditMsg().trim();
            if (!StringUtils.hasText(auditMsg)) {
                throw new BusinessException(400, "驳回预约时必须填写驳回原因");
            }
            if (auditMsg.length() > 200) {
                throw new BusinessException(400, "驳回原因不能超过 200 个字符");
            }
        }

        int rows = reservationMapper.update(null, new LambdaUpdateWrapper<Reservation>()
                .eq(Reservation::getId, reservation.getId())
                .eq(Reservation::getAuditStatus, 0)
                .set(Reservation::getAuditStatus, auditStatus)
                .set(Reservation::getAuditMsg, auditMsg)
                .set(Reservation::getAuditTime, timeProvider.now()));
        if (rows == 0) {
            throw new BusinessException(409, "预约状态已变化，请刷新后重试");
        }
        return toVOs(List.of(reservationMapper.selectById(reservation.getId()))).get(0);
    }

    public PageResult<ReservationVO> all(int pageNum, int pageSize, Long labId,
                                         LocalDate date, Integer auditStatus) {
        int safePageNum = Math.max(pageNum, 1);
        int safePageSize = Math.min(Math.max(pageSize, 1), 100);
        LambdaQueryWrapper<Reservation> wrapper = new LambdaQueryWrapper<>();
        if (labId != null) {
            wrapper.eq(Reservation::getLabId, labId);
        }
        if (date != null) {
            wrapper.eq(Reservation::getReserveDate, date);
        }
        if (auditStatus != null) {
            wrapper.eq(Reservation::getAuditStatus, auditStatus);
        }
        wrapper.orderByDesc(Reservation::getCreateTime).orderByDesc(Reservation::getId);
        Page<Reservation> page = reservationMapper.selectPage(new Page<>(safePageNum, safePageSize), wrapper);
        return new PageResult<>(toVOs(page.getRecords()), page.getTotal(), safePageNum, safePageSize);
    }

    public AvailabilityVO availability(Long labId, LocalDate date) {
        if (date == null) {
            throw new BusinessException(400, "请选择查询日期");
        }
        Lab lab = labId == null ? null : labMapper.selectById(labId);
        if (lab == null) {
            throw new BusinessException(404, "机房不存在");
        }

        int weekDay = date.getDayOfWeek().getValue();
        List<FixedSchedule> fixedSlots = fixedScheduleMapper.selectList(
                new LambdaQueryWrapper<FixedSchedule>()
                        .eq(FixedSchedule::getLabId, labId)
                        .eq(FixedSchedule::getWeekDay, weekDay));
        List<Reservation> approved = reservationMapper.selectList(
                new LambdaQueryWrapper<Reservation>()
                        .eq(Reservation::getLabId, labId)
                        .eq(Reservation::getReserveDate, date)
                        .eq(Reservation::getAuditStatus, 1));

        int cursorMinute = lab.getOpenStart().getHour() * 60 + lab.getOpenStart().getMinute();
        int closeMinute = lab.getOpenEnd().getHour() * 60 + lab.getOpenEnd().getMinute();
        LocalDate today = timeProvider.today();
        LocalTime now = timeProvider.nowTime();
        int nowMinute = now.getHour() * 60 + now.getMinute();
        boolean disabled = lab.getStatus() == null || lab.getStatus() != 1;

        List<AvailabilityVO.SlotVO> slots = new ArrayList<>();
        while (cursorMinute < closeMinute) {
            int nextMinute = Math.min(cursorMinute + 60, closeMinute);
            LocalTime slotStart = minuteToTime(cursorMinute);
            LocalTime slotEnd = minuteToTime(nextMinute);

            String status;
            String remark;
            if (disabled) {
                status = "CLOSED";
                remark = "机房暂未开放";
            } else if (date.isBefore(today) || (date.equals(today) && cursorMinute <= nowMinute)) {
                status = "PAST";
                remark = "时段已过";
            } else {
                FixedSchedule fixed = fixedSlots.stream()
                        .filter(item -> item.getStartTime().isBefore(slotEnd)
                                && item.getEndTime().isAfter(slotStart))
                        .findFirst().orElse(null);
                Reservation occupied = approved.stream()
                        .filter(item -> item.getStartTime().isBefore(slotEnd)
                                && item.getEndTime().isAfter(slotStart))
                        .findFirst().orElse(null);
                if (fixed != null) {
                    status = "FIXED";
                    remark = StringUtils.hasText(fixed.getRemark()) ? fixed.getRemark() : "课程固定占用";
                } else if (occupied != null) {
                    status = "RESERVED";
                    remark = "已被预约";
                } else {
                    status = "AVAILABLE";
                    remark = "可预约";
                }
            }

            slots.add(AvailabilityVO.SlotVO.builder()
                    .startTime(slotStart).endTime(slotEnd).status(status).remark(remark).build());
            cursorMinute = nextMinute;
        }

        return AvailabilityVO.builder()
                .labId(lab.getId())
                .labName(lab.getLabName())
                .capacity(lab.getCapacity())
                .date(date)
                .weekDay(weekDay)
                .open(!disabled)
                .openStart(lab.getOpenStart())
                .openEnd(lab.getOpenEnd())
                .slots(slots)
                .build();
    }

    private void validateOpenAndTime(Lab lab, LocalDate date, LocalTime start, LocalTime end) {
        if (date == null || start == null || end == null) {
            throw new BusinessException(400, "请选择预约日期和时段");
        }
        if (!start.isBefore(end)) {
            throw new BusinessException(400, "结束时间必须晚于开始时间");
        }
        if (start.isBefore(lab.getOpenStart()) || end.isAfter(lab.getOpenEnd())) {
            throw new BusinessException(400, "预约时段需在机房开放时间内（"
                    + lab.getOpenStart() + "–" + lab.getOpenEnd() + "）");
        }
        LocalDate today = timeProvider.today();
        if (date.isBefore(today)) {
            throw new BusinessException(400, "不能预约过去的日期");
        }
        if (date.equals(today) && !start.isAfter(timeProvider.nowTime())) {
            throw new BusinessException(400, "预约开始时间必须晚于当前时间");
        }
    }

    private void ensureNoBookingConflict(Long labId, LocalDate date, LocalTime start, LocalTime end, Long excludeId) {
        int weekDay = date.getDayOfWeek().getValue();
        long fixedCount = fixedScheduleMapper.selectCount(new LambdaQueryWrapper<FixedSchedule>()
                .eq(FixedSchedule::getLabId, labId)
                .eq(FixedSchedule::getWeekDay, weekDay)
                .lt(FixedSchedule::getStartTime, end)
                .gt(FixedSchedule::getEndTime, start));
        if (fixedCount > 0) {
            throw new BusinessException(409, "该时段与课程固定占用冲突，请选择其他时段");
        }

        long approvedCount = reservationMapper.selectCount(new LambdaQueryWrapper<Reservation>()
                .eq(Reservation::getLabId, labId)
                .eq(Reservation::getReserveDate, date)
                .eq(Reservation::getAuditStatus, 1)
                .lt(Reservation::getStartTime, end)
                .gt(Reservation::getEndTime, start)
                .ne(excludeId != null, Reservation::getId, excludeId));
        if (approvedCount > 0) {
            throw new BusinessException(409, "该时段已被预约，请选择其他时段");
        }
    }

    private Reservation requireReservation(Long id) {
        Reservation reservation = id == null ? null : reservationMapper.selectById(id);
        if (reservation == null) {
            throw new BusinessException(404, "预约不存在");
        }
        return reservation;
    }

    private List<ReservationVO> toVOs(List<Reservation> rows) {
        if (rows.isEmpty()) {
            return List.of();
        }
        Set<Long> userIds = new HashSet<>();
        Set<Long> labIds = new HashSet<>();
        for (Reservation row : rows) {
            userIds.add(row.getUserId());
            labIds.add(row.getLabId());
        }
        Map<Long, User> users = userIds.isEmpty() ? Collections.emptyMap()
                : userMapper.selectBatchIds(userIds).stream()
                .collect(Collectors.toMap(User::getId, Function.identity()));
        Map<Long, Lab> labs = labIds.isEmpty() ? Collections.emptyMap()
                : labMapper.selectBatchIds(labIds).stream()
                .collect(Collectors.toMap(Lab::getId, Function.identity()));
        return rows.stream().map(row -> toVO(row, users.get(row.getUserId()), labs.get(row.getLabId()))).toList();
    }

    private ReservationVO toVO(Reservation item, User user, Lab lab) {
        return ReservationVO.builder()
                .id(item.getId())
                .labId(item.getLabId())
                .labName(lab == null ? "未知机房" : lab.getLabName())
                .userId(item.getUserId())
                .username(user == null ? "-" : user.getUsername())
                .realName(user == null ? "未知用户" : user.getRealName())
                .reserveDate(item.getReserveDate())
                .startTime(item.getStartTime())
                .endTime(item.getEndTime())
                .peopleNum(item.getPeopleNum())
                .purpose(item.getPurpose())
                .auditStatus(item.getAuditStatus())
                .auditMsg(item.getAuditMsg())
                .createTime(item.getCreateTime())
                .auditTime(item.getAuditTime())
                .build();
    }

    private LocalTime normalize(LocalTime time) {
        return time == null ? null : time.withSecond(0).withNano(0);
    }

    private LocalTime minuteToTime(int minute) {
        return LocalTime.of(minute / 60, minute % 60);
    }
}