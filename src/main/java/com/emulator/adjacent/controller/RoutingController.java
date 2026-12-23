package com.emulator.adjacent.controller;

import com.emulator.adjacent.config.RoutingConfig;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
public class RoutingController {

    private final RoutingConfig routingConfig;

    public RoutingController(RoutingConfig routingConfig) {
        this.routingConfig = routingConfig;
    }

    @GetMapping("/api/routing")
    public ResponseEntity<Map<String, Object>> getRouting() {
        return ResponseEntity.ok(routingConfig.toMap());
    }

    @PostMapping("/api/routing")
    public ResponseEntity<Map<String, Object>> updateRouting(@RequestBody Map<String, Object> body) {
        String outTransactions = body.get("outTransactions") != null ? body.get("outTransactions").toString() : null;
        String rsTransactions = body.get("rsTransactions") != null ? body.get("rsTransactions").toString() : null;
        String defaultTopic = body.get("defaultTopic") != null ? body.get("defaultTopic").toString() : null;
        Long delayMs = null;
        if (body.get("delayMs") != null) {
            delayMs = Long.valueOf(body.get("delayMs").toString());
        }
        routingConfig.update(outTransactions, rsTransactions, defaultTopic, delayMs);
        return ResponseEntity.ok(routingConfig.toMap());
    }
}