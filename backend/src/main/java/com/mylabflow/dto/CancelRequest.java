package com.mylabflow.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class CancelRequest {
    @NotNull(message = "预约 ID 不能为空")
    private Long id;
}