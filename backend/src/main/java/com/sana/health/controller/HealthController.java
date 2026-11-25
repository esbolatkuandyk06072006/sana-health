package com.sana.health.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/health")
@Tag(name = "Health", description = "Состояние сервиса Sana Smart Clinic")
public class HealthController {

    @GetMapping
    @Operation(summary = "Проверка работоспособности сервера")
    public Map<String, Object> health() {
        return Map.of(
            "status", "UP",
            "service", "sana-health",
            "timestamp", Instant.now()
        );
    }
}
