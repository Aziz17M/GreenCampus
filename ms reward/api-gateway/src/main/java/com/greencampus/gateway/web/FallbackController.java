package com.greencampus.gateway.web;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.Map;

/**
 * Reponse de repli renvoyee par le filtre CircuitBreaker quand un microservice est
 * indisponible, trop lent ou que son disjoncteur est ouvert.
 */
@RestController
public class FallbackController {

    @RequestMapping("/fallback/{service}")
    public ResponseEntity<Map<String, Object>> fallback(@PathVariable String service) {
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(Map.of(
                "status", 503,
                "error", "Service Unavailable",
                "service", service,
                "message", "Le service " + service + " est momentanement indisponible. Veuillez reessayer plus tard.",
                "timestamp", Instant.now().toString()));
    }
}
