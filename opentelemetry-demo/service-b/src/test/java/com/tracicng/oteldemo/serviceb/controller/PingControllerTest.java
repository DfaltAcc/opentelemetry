package com.tracicng.oteldemo.serviceb.controller;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(PingController.class)
class PingControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void ping_returns200WithCorrectBody() throws Exception {
        mockMvc.perform(get("/api/ping"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("pong"))
                .andExpect(jsonPath("$.service").value("service-b"));
    }

    // Property 6: Slow scenario produces elevated span duration
    // Validates: Requirements 5.1
    @Test
    void slow_returns200AndTakesAtLeast2500ms() throws Exception {
        long start = System.currentTimeMillis();
        mockMvc.perform(get("/api/slow"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("slow response"));
        long elapsed = System.currentTimeMillis() - start;
        assert elapsed >= 2500 : "Expected >= 2500ms but was " + elapsed + "ms";
    }

    // Property 7 & 8: Error scenario — Validates: Requirements 5.2, 5.3
    @Test
    void error_returns500() throws Exception {
        mockMvc.perform(get("/api/error"))
                .andExpect(status().isInternalServerError());
    }
}
