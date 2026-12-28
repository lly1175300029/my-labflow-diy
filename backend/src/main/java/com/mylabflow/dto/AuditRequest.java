package com.mylabflow.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class AuditRequest {
    @NotNull(message = "预约 ID 不能为空")
    private Long id;

    @NotNull(message = "请选择审核结果")
    @Min(value = 1, message = "审核结果只能为通过或驳回")
    @Max(value = 2, message = "审核结果只能为通过或驳回")
    private Integer auditStatus;

    @Size(max = 200, message = "审核意见不能超过 200 个字符")
    private String auditMsg;
}