package com.tracicng.oteldemo.serviceb.controller;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api")
public class PingController {

    private static final Logger log = LoggerFactory.getLogger(PingController.class);

    @GetMapping("/ping")
    public ResponseEntity<Map<String, String>> ping() {
        log.info("Handling /api/ping request");
        return ResponseEntity.ok(Map.of("message", "pong", "service", "service-b"));
    }

    @GetMapping("/slow")
    public ResponseEntity<Map<String, String>> slow() throws InterruptedException {
        log.info("Handling /api/slow request — sleeping 2500ms");
        Thread.sleep(2500);
        return ResponseEntity.ok(Map.of("message", "slow response"));
    }

    @GetMapping("/error")
    public ResponseEntity<Map<String, String>> error() {
        log.error("Handling /api/error request — throwing deliberate error");
        throw new RuntimeException("deliberate error");
    }
}
