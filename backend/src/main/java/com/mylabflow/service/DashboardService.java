package com.mylabflow.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fasterxml.jackson.core.type.TypeReference;
import com.mylabflow.common.TimeProvider;
import com.mylabflow.entity.Lab;
import com.mylabflow.entity.Reservation;
import com.mylabflow.mapper.LabMapper;
import com.mylabflow.mapper.ReservationMapper;
import com.mylabflow.vo.DashboardStatVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class DashboardService {

    private static final TypeReference<DashboardStatVO> STAT_TYPE = new TypeReference<>() {};
    private static final DateTimeFormatter LABEL_FORMAT = DateTimeFormatter.ofPattern("MM-dd");

    private final ReservationMapper reservationMapper;
    private final LabMapper labMapper;
    private final CacheService cacheService;
    private final TimeProvider timeProvider;

    public DashboardStatVO getStat() {
        DashboardStatVO cached = cacheService.get(CacheKeys.STAT, STAT_TYPE);
        if (cached != null) {
            return cached;
        }

        LocalDate today = timeProvider.today();
        LocalDateTime todayStart = today.atStartOfDay();
        LocalDateTime tomorrowStart = today.plusDays(1).atStartOfDay();
        LocalDate trendStart = today.minusDays(6);

        long labTotal = labMapper.selectCount(null);
        long enabledLabCount = labMapper.selectCount(new LambdaQueryWrapper<Lab>().eq(Lab::getStatus, 1));
        long todayNew = reservationMapper.selectCount(new LambdaQueryWrapper<Reservation>()
                .ge(Reservation::getCreateTime, todayStart)
                .lt(Reservation::getCreateTime, tomorrowStart));
        long pending = countByStatus(0);
        long approved = countByStatus(1);
        long rejected = countByStatus(2);
        long cancelled = countByStatus(3);

        List<Reservation> weekRows = reservationMapper.selectList(new LambdaQueryWrapper<Reservation>()
                .select(Reservation::getCreateTime)
                .ge(Reservation::getCreateTime, trendStart.atStartOfDay())
                .lt(Reservation::getCreateTime, tomorrowStart));
        Map<LocalDate, Long> perDay = weekRows.stream()
                .filter(item -> item.getCreateTime() != null)
                .collect(Collectors.groupingBy(item -> item.getCreateTime().toLocalDate(), Collectors.counting()));

        List<DashboardStatVO.TrendPoint> trend = new ArrayList<>();
        for (int i = 6; i >= 0; i--) {
            LocalDate day = today.minusDays(i);
            trend.add(DashboardStatVO.TrendPoint.builder()
                    .date(day.format(LABEL_FORMAT))
                    .fullDate(day.toString())
                    .count(perDay.getOrDefault(day, 0L))
                    .build());
        }
        List<DashboardStatVO.StatusCount> distribution = List.of(
                statusCount(0, "待审核", pending),
                statusCount(1, "已通过", approved),
                statusCount(2, "已驳回", rejected),
                statusCount(3, "已取消", cancelled)
        );

        DashboardStatVO stat = DashboardStatVO.builder()
                .labTotal(labTotal)
                .enabledLabCount(enabledLabCount)
                .todayNew(todayNew)
                .pendingCount(pending)
                .approvedCount(approved)
                .trend(trend)
                .statusDistribution(distribution)
                .build();
        cacheService.put(CacheKeys.STAT, stat, CacheKeys.STAT_TTL);
        return stat;
    }

    private long countByStatus(int status) {
        return reservationMapper.selectCount(
                new LambdaQueryWrapper<Reservation>().eq(Reservation::getAuditStatus, status));
    }

    private DashboardStatVO.StatusCount statusCount(int status, String label, long count) {
        return DashboardStatVO.StatusCount.builder().status(status).label(label).count(count).build();
    }
}