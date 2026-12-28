package com.mylabflow.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.time.LocalTime;

@Data
public class FixedScheduleRequest {
    private Long id;

    @NotNull(message = "请选择机房")
    private Long labId;

    @NotNull(message = "请选择星期")
    @Min(value = 1, message = "星期取值范围为 1–7")
    @Max(value = 7, message = "星期取值范围为 1–7")
    private Integer weekDay;

    @NotNull(message = "请选择占用开始时间")
    @JsonFormat(pattern = "HH:mm")
    private LocalTime startTime;

    @NotNull(message = "请选择占用结束时间")
    @JsonFormat(pattern = "HH:mm")
    private LocalTime endTime;

    @Size(max = 200, message = "备注不能超过 200 个字符")
    private String remark;
}