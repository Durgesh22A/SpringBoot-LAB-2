package com.campus.lending.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

@RestController
public class HealthController {

    @GetMapping("/health")
    public String health() {
        return "Campus Equipment Lending API is LIVE and HEALTHY";
    }

    @GetMapping("/api/v1/status")
    public Map<String, Object> status() {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("service", "Campus Equipment Lending");
        map.put("status", "Running");
        map.put("version", "1.0.0");
        map.put("timestamp", LocalDateTime.now().toString());
        return map;
    }
}
