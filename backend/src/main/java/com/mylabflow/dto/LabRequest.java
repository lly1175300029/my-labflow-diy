package com.mylabflow.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.time.LocalTime;

@Data
public class LabRequest {
    private Long id;

    @NotBlank(message = "请输入机房名称")
    @Size(max = 100, message = "机房名称不能超过 100 个字符")
    private String labName;

    @NotNull(message = "请输入最大容纳人数")
    @Min(value = 1, message = "容纳人数至少为 1 人")
    @Max(value = 5000, message = "容纳人数不能超过 5000 人")
    private Integer capacity;

    @NotNull(message = "请选择开放开始时间")
    @JsonFormat(pattern = "HH:mm")
    private LocalTime openStart;

    @NotNull(message = "请选择开放结束时间")
    @JsonFormat(pattern = "HH:mm")
    private LocalTime openEnd;

    @Min(value = 0, message = "机房状态不合法")
    @Max(value = 1, message = "机房状态不合法")
    private Integer status;

    @Size(max = 200, message = "备注不能超过 200 个字符")
    private String remark;
}