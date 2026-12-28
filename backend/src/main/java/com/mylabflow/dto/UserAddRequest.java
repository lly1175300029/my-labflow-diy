package com.mylabflow.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class UserAddRequest {
    @NotBlank(message = "请输入登录账号")
    @Pattern(regexp = "^[a-zA-Z0-9_]{4,30}$", message = "账号需为 4–30 位字母、数字或下划线")
    private String username;

    @NotBlank(message = "请输入初始密码")
    @Size(min = 6, max = 32, message = "初始密码长度需为 6–32 位")
    private String password;

    @NotBlank(message = "请输入学生姓名")
    @Size(max = 50, message = "姓名不能超过 50 个字符")
    private String realName;
}