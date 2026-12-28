package com.mylabflow.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.mylabflow.entity.Lab;
import com.mylabflow.entity.Reservation;
import com.mylabflow.entity.User;
import com.mylabflow.mapper.LabMapper;
import com.mylabflow.mapper.ReservationMapper;
import com.mylabflow.mapper.UserMapper;
import com.mylabflow.vo.ReservationVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ReservationExportService {

    private final ReservationMapper reservationMapper;
    private final UserMapper userMapper;
    private final LabMapper labMapper;
    private final ExcelExportService excelExportService;

    public byte[] export(Long labId, LocalDate date, Integer auditStatus) {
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
        List<Reservation> rows = reservationMapper.selectList(wrapper);
        List<ReservationVO> vos = rows.stream().map(row -> toVO(row,
                userMapper.selectById(row.getUserId()),
                labMapper.selectById(row.getLabId()))).toList();
        return excelExportService.export(vos);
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
}