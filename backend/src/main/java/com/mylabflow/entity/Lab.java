package com.mylabflow.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalTime;

@Data
@TableName("lab")
public class Lab {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String labName;
    private Integer capacity;
    private LocalTime openStart;
    private LocalTime openEnd;
    private Integer status;
    private String remark;
}