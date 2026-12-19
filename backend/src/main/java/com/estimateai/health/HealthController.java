package com.estimateai.health;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
public class HealthController {

    private final org.springframework.boot.actuate.health.HealthEndpoint healthEndpoint;

    public HealthController(org.springframework.boot.actuate.health.HealthEndpoint healthEndpoint) {
        this.healthEndpoint = healthEndpoint;
    }

    @GetMapping("/health")
    public Map<String, Object> health() {
        return Map.of("status", "UP", "service", "estimateai-backend");
    }

    @GetMapping("/ready")
    public ResponseEntity<Map<String, Object>> ready() {
        var health = healthEndpoint.health();
        boolean up = health.getStatus().getCode().equals("UP");
        Map<String, Object> body = Map.of(
                "status", up ? "READY" : "NOT_READY",
                "service", "estimateai-backend"
        );
        return up ? ResponseEntity.ok(body) : ResponseEntity.status(503).body(body);
    }
}
