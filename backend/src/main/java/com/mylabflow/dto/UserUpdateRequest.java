package com.mylabflow.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class UserUpdateRequest {
    @NotNull(message = "用户 ID 不能为空")
    private Long id;

    @NotBlank(message = "请输入学生姓名")
    @Size(max = 50, message = "姓名不能超过 50 个字符")
    private String realName;

    @NotNull(message = "请选择账号状态")
    @Min(value = 0, message = "账号状态不合法")
    @Max(value = 1, message = "账号状态不合法")
    private Integer status;
}