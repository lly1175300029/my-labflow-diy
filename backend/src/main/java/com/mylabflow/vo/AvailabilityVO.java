package com.mylabflow.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AvailabilityVO {
    private Long labId;
    private String labName;
    private Integer capacity;
    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate date;
    private Integer weekDay;
    private boolean open;
    @JsonFormat(pattern = "HH:mm")
    private LocalTime openStart;
    @JsonFormat(pattern = "HH:mm")
    private LocalTime openEnd;
    private List<SlotVO> slots;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class SlotVO {
        @JsonFormat(pattern = "HH:mm")
        private LocalTime startTime;
        @JsonFormat(pattern = "HH:mm")
        private LocalTime endTime;
        private String status;
        private String remark;
    }
}