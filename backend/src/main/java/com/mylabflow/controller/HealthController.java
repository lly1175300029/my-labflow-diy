package com.mylabflow.controller;

import com.mylabflow.service.CacheService;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/health")
@RequiredArgsConstructor
public class HealthController {

    private final JdbcTemplate jdbcTemplate;
    private final CacheService cacheService;

    @GetMapping
    public Map<String, Object> health() {
        Integer result = jdbcTemplate.queryForObject("SELECT 1", Integer.class);
        boolean databaseUp = result != null && result == 1;

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("status", "UP");
        data.put("service", "my-labflow-backend");
        data.put("database", databaseUp ? "UP" : "DOWN");
        data.put("cache", cacheService.ping());
        data.put("time", LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")));
        return data;
    }
}