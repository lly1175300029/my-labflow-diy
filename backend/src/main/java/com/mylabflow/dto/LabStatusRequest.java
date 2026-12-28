package com.mylabflow.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class LabStatusRequest {
    @NotNull(message = "机房 ID 不能为空")
    private Long id;

    @NotNull(message = "请选择机房状态")
    @Min(value = 0, message = "机房状态不合法")
    @Max(value = 1, message = "机房状态不合法")
    private Integer status;
}