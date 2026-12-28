package com.mylabflow.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalTime;

@Data
public class ReservationAddRequest {
    @NotNull(message = "请选择机房")
    private Long labId;

    @NotNull(message = "请选择预约日期")
    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate reserveDate;

    @NotNull(message = "请选择开始时间")
    @JsonFormat(pattern = "HH:mm")
    private LocalTime startTime;

    @NotNull(message = "请选择结束时间")
    @JsonFormat(pattern = "HH:mm")
    private LocalTime endTime;

    @NotNull(message = "请输入预约人数")
    @Min(value = 1, message = "预约人数至少为 1 人")
    private Integer peopleNum;

    @NotBlank(message = "请填写预约用途")
    @Size(max = 200, message = "预约用途不能超过 200 个字符")
    private String purpose;
}