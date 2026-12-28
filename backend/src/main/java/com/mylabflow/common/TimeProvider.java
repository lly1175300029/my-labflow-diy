package com.mylabflow.common;

import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;

@Component
public class TimeProvider {
    public static final ZoneId ZONE = ZoneId.of("Asia/Shanghai");

    public LocalDate today() {
        return LocalDate.now(ZONE);
    }

    public LocalTime nowTime() {
        return LocalTime.now(ZONE).withNano(0);
    }

    public LocalDateTime now() {
        return LocalDateTime.now(ZONE).withNano(0);
    }
}