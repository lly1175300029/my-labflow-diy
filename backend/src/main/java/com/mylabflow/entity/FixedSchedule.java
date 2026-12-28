package com.mylabflow.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalTime;

@Data
@TableName("fixed_schedule")
public class FixedSchedule {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long labId;
    private Integer weekDay;
    private LocalTime startTime;
    private LocalTime endTime;
    private String remark;
}