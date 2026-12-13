package com.tracicng.oteldemo.servicea.controller;

import com.tracicng.oteldemo.servicea.metrics.MetricsService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.client.RestTemplate;

import java.util.Map;

@RestController
@RequestMapping("/api")
public class ApiController {

    private static final Logger log = LoggerFactory.getLogger(ApiController.class);

    private final RestTemplate restTemplate;
    private final MetricsService metricsService;

    @Value("${service.b.url:http://service-b:8081}")
    private String serviceBUrl;

    public ApiController(RestTemplate restTemplate, MetricsService metricsService) {
        this.restTemplate = restTemplate;
        this.metricsService = metricsService;
    }

    @GetMapping("/hello")
    public ResponseEntity<Map<String, Object>> hello() {
        try {
            Map<?, ?> bResponse = restTemplate.getForObject(
                    serviceBUrl + "/api/ping", Map.class);
            metricsService.record("2xx");
            log.info("Service B responded successfully");
            return ResponseEntity.ok(Map.of(
                    "message", "hello from service-a",
                    "serviceB", bResponse != null ? bResponse : Map.of()
            ));
        } catch (Exception e) {
            metricsService.record("5xx");
            log.error("Failed to call Service B: {}", e.getMessage(), e);
            return ResponseEntity.status(502)
                    .body(Map.of("error", "Service B unavailable"));
        }
    }

    @GetMapping("/slow")
    public ResponseEntity<Map<String, Object>> slow() {
        try {
            Map<?, ?> bResponse = restTemplate.getForObject(
                    serviceBUrl + "/api/slow", Map.class);
            return ResponseEntity.ok(Map.of(
                    "message", "slow call completed",
                    "serviceB", bResponse != null ? bResponse : Map.of()
            ));
        } catch (Exception e) {
            log.error("Slow call to Service B failed: {}", e.getMessage(), e);
            return ResponseEntity.status(502)
                    .body(Map.of("error", "Service B unavailable"));
        }
    }

    @GetMapping("/error")
    public ResponseEntity<Map<String, Object>> error() {
        try {
            Map<?, ?> bResponse = restTemplate.getForObject(
                    serviceBUrl + "/api/error", Map.class);
            return ResponseEntity.ok(Map.of("serviceB", bResponse != null ? bResponse : Map.of()));
        } catch (Exception e) {
            log.error("Error call to Service B failed: {}", e.getMessage(), e);
            return ResponseEntity.status(502)
                    .body(Map.of("error", "Service B returned an error"));
        }
    }
}
