package com.mylabflow.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DashboardStatVO {
    private long labTotal;
    private long enabledLabCount;
    private long todayNew;
    private long pendingCount;
    private long approvedCount;
    private List<TrendPoint> trend;
    private List<StatusCount> statusDistribution;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class TrendPoint {
        private String date;
        private String fullDate;
        private long count;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class StatusCount {
        private int status;
        private String label;
        private long count;
    }
}