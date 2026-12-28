package com.mylabflow.service;

import java.time.Duration;

public final class CacheKeys {
    public static final String LAB_ALL = "learn:lab:list:all";
    public static final String LAB_ENABLED = "learn:lab:list:enabled";
    public static final String STAT = "learn:stats:dashboard";
    public static final Duration LAB_TTL = Duration.ofMinutes(30);
    public static final Duration STAT_TTL = Duration.ofSeconds(60);

    private CacheKeys() {
    }

    public static String labDetail(Long id) {
        return "learn:lab:detail:" + id;
    }
}