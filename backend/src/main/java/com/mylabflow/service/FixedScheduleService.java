package com.mylabflow.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.mylabflow.common.BusinessException;
import com.mylabflow.common.TimeProvider;
import com.mylabflow.dto.FixedScheduleRequest;
import com.mylabflow.entity.FixedSchedule;
import com.mylabflow.entity.Lab;
import com.mylabflow.entity.Reservation;
import com.mylabflow.mapper.FixedScheduleMapper;
import com.mylabflow.mapper.LabMapper;
import com.mylabflow.mapper.ReservationMapper;
import com.mylabflow.vo.FixedScheduleVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class FixedScheduleService {

    private final FixedScheduleMapper fixedScheduleMapper;
    private final LabMapper labMapper;
    private final ReservationMapper reservationMapper;
    private final TimeProvider timeProvider;

    public List<FixedScheduleVO> list(Long labId) {
        LambdaQueryWrapper<FixedSchedule> wrapper = new LambdaQueryWrapper<FixedSchedule>()
                .orderByAsc(FixedSchedule::getWeekDay)
                .orderByAsc(FixedSchedule::getStartTime)
                .orderByAsc(FixedSchedule::getId);
        if (labId != null) {
            wrapper.eq(FixedSchedule::getLabId, labId);
        }
        Map<Long, String> labNames = labMapper.selectList(null).stream()
                .collect(Collectors.toMap(Lab::getId, Lab::getLabName));
        return fixedScheduleMapper.selectList(wrapper).stream()
                .map(item -> toVO(item, labNames.getOrDefault(item.getLabId(), "未知机房")))
                .toList();
    }

    @Transactional
    public FixedScheduleVO add(FixedScheduleRequest request) {
        Lab lab = requireLab(request.getLabId());
        validateTime(request, lab);
        ensureNoFixedOverlap(request.getLabId(), request.getWeekDay(),
                request.getStartTime(), request.getEndTime(), null);
        ensureNoApprovedReservationConflict(request.getLabId(), request.getWeekDay(),
                request.getStartTime(), request.getEndTime());

        FixedSchedule entity = new FixedSchedule();
        entity.setLabId(request.getLabId());
        entity.setWeekDay(request.getWeekDay());
        entity.setStartTime(request.getStartTime());
        entity.setEndTime(request.getEndTime());
        entity.setRemark(trimToEmpty(request.getRemark()));
        fixedScheduleMapper.insert(entity);
        return toVO(entity, lab.getLabName());
    }

    @Transactional
    public FixedScheduleVO update(FixedScheduleRequest request) {
        if (request.getId() == null) {
            throw new BusinessException(400, "固定时段 ID 不能为空");
        }
        FixedSchedule existing = fixedScheduleMapper.selectById(request.getId());
        if (existing == null) {
            throw new BusinessException(404, "固定时段不存在");
        }
        Lab lab = requireLab(request.getLabId());
        validateTime(request, lab);
        ensureNoFixedOverlap(request.getLabId(), request.getWeekDay(),
                request.getStartTime(), request.getEndTime(), existing.getId());
        ensureNoApprovedReservationConflict(request.getLabId(), request.getWeekDay(),
                request.getStartTime(), request.getEndTime());

        existing.setLabId(request.getLabId());
        existing.setWeekDay(request.getWeekDay());
        existing.setStartTime(request.getStartTime());
        existing.setEndTime(request.getEndTime());
        existing.setRemark(trimToEmpty(request.getRemark()));
        fixedScheduleMapper.updateById(existing);
        return toVO(existing, lab.getLabName());
    }

    @Transactional
    public void delete(Long id) {
        FixedSchedule existing = id == null ? null : fixedScheduleMapper.selectById(id);
        if (existing == null) {
            throw new BusinessException(404, "固定时段不存在");
        }
        fixedScheduleMapper.deleteById(id);
    }

    private Lab requireLab(Long labId) {
        Lab lab = labId == null ? null : labMapper.selectById(labId);
        if (lab == null) {
            throw new BusinessException(404, "机房不存在");
        }
        return lab;
    }

    private void validateTime(FixedScheduleRequest request, Lab lab) {
        LocalTime start = request.getStartTime().withSecond(0).withNano(0);
        LocalTime end = request.getEndTime().withSecond(0).withNano(0);
        request.setStartTime(start);
        request.setEndTime(end);
        if (!start.isBefore(end)) {
            throw new BusinessException(400, "占用结束时间必须晚于开始时间");
        }
        if (start.isBefore(lab.getOpenStart()) || end.isAfter(lab.getOpenEnd())) {
            throw new BusinessException(400, "课程占用时段需在机房开放时间内");
        }
    }

    private void ensureNoFixedOverlap(Long labId, Integer weekDay, LocalTime start, LocalTime end, Long excludeId) {
        LambdaQueryWrapper<FixedSchedule> wrapper = new LambdaQueryWrapper<FixedSchedule>()
                .eq(FixedSchedule::getLabId, labId)
                .eq(FixedSchedule::getWeekDay, weekDay)
                .lt(FixedSchedule::getStartTime, end)
                .gt(FixedSchedule::getEndTime, start)
                .ne(excludeId != null, FixedSchedule::getId, excludeId);
        if (fixedScheduleMapper.selectCount(wrapper) > 0) {
            throw new BusinessException(409, "该机房在所选星期已有重叠的固定时段");
        }
    }

    private void ensureNoApprovedReservationConflict(Long labId, Integer weekDay, LocalTime start, LocalTime end) {
        List<Reservation> candidates = reservationMapper.selectList(new LambdaQueryWrapper<Reservation>()
                .eq(Reservation::getLabId, labId)
                .eq(Reservation::getAuditStatus, 1)
                .ge(Reservation::getReserveDate, timeProvider.today())
                .lt(Reservation::getStartTime, end)
                .gt(Reservation::getEndTime, start));
        boolean conflict = candidates.stream()
                .anyMatch(item -> item.getReserveDate().getDayOfWeek().getValue() == weekDay);
        if (conflict) {
            throw new BusinessException(409, "该时段与已通过的预约冲突，请先处理相关预约");
        }
    }

    private String trimToEmpty(String value) {
        return StringUtils.hasText(value) ? value.trim() : "";
    }

    private FixedScheduleVO toVO(FixedSchedule item, String labName) {
        return FixedScheduleVO.builder()
                .id(item.getId())
                .labId(item.getLabId())
                .labName(labName)
                .weekDay(item.getWeekDay())
                .startTime(item.getStartTime())
                .endTime(item.getEndTime())
                .remark(item.getRemark())
                .build();
    }
}