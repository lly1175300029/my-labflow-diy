package com.mylabflow.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LabVO {
    private Long id;
    private String labName;
    private Integer capacity;
    @JsonFormat(pattern = "HH:mm")
    private LocalTime openStart;
    @JsonFormat(pattern = "HH:mm")
    private LocalTime openEnd;
    private Integer status;
    private String remark;
}