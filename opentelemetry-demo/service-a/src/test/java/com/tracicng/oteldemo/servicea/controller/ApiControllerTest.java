package com.tracicng.oteldemo.servicea.controller;

import com.tracicng.oteldemo.servicea.metrics.MetricsService;
import net.jqwik.api.*;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.ResponseEntity;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

// Property 1 & 2: Distributed trace — Validates: Requirements 1.2, 1.3
@WebMvcTest(ApiController.class)
class ApiControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private RestTemplate restTemplate;

    @MockBean
    private MetricsService metricsService;

    @Test
    void hello_successPath_returns200AndRecords2xx() throws Exception {
        when(restTemplate.getForObject(anyString(), eq(Map.class)))
                .thenReturn(Map.of("message", "pong", "service", "service-b"));

        mockMvc.perform(get("/api/hello"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("hello from service-a"));

        verify(metricsService).record("2xx");
    }

    @Test
    void hello_serviceBDown_returns502AndRecords5xx() throws Exception {
        when(restTemplate.getForObject(anyString(), eq(Map.class)))
                .thenThrow(new RestClientException("connection refused"));

        mockMvc.perform(get("/api/hello"))
                .andExpect(status().isBadGateway())
                .andExpect(jsonPath("$.error").value("Service B unavailable"));

        verify(metricsService).record("5xx");
    }

    @Test
    void slow_serviceBDown_returns502() throws Exception {
        when(restTemplate.getForObject(contains("/api/slow"), eq(Map.class)))
                .thenThrow(new RestClientException("timeout"));

        mockMvc.perform(get("/api/slow"))
                .andExpect(status().isBadGateway());
    }

    @Test
    void error_serviceBError_returns502() throws Exception {
        when(restTemplate.getForObject(contains("/api/error"), eq(Map.class)))
                .thenThrow(new RestClientException("500 Internal Server Error"));

        mockMvc.perform(get("/api/error"))
                .andExpect(status().isBadGateway())
                .andExpect(jsonPath("$.error").value("Service B returned an error"));
    }

    // Feature: otel-poc, Property 4: Custom metric carries status attribute
    // Validates: Requirements 3.3
    @Property(tries = 100)
    void property4_statusGroupAttributeAlwaysSet(@ForAll boolean simulateSuccess) {
        RestTemplate rt = mock(RestTemplate.class);
        MetricsService ms = mock(MetricsService.class);

        ApiController controller = new ApiController(rt, ms);

        if (simulateSuccess) {
            when(rt.getForObject(anyString(), eq(Map.class)))
                    .thenReturn(Map.of("message", "pong", "service", "service-b"));
        } else {
            when(rt.getForObject(anyString(), eq(Map.class)))
                    .thenThrow(new RestClientException("connection refused"));
        }

        ResponseEntity<?> response = controller.hello();

        // Capture the status group argument passed to record()
        ArgumentCaptor<String> captor = ArgumentCaptor.forClass(String.class);
        verify(ms).record(captor.capture());

        String statusGroup = captor.getValue();

        // The http.status_group attribute MUST always be set (non-null, non-empty)
        assertThat(statusGroup)
                .as("http.status_group attribute must always be set")
                .isNotNull()
                .isNotEmpty();

        // It MUST be either "2xx" (success) or "5xx" (error)
        assertThat(statusGroup)
                .as("http.status_group must be 2xx on success or 5xx on error")
                .isIn("2xx", "5xx");

        // The value MUST correlate with the actual outcome
        if (simulateSuccess) {
            assertThat(statusGroup).isEqualTo("2xx");
            assertThat(response.getStatusCodeValue()).isEqualTo(200);
        } else {
            assertThat(statusGroup).isEqualTo("5xx");
            assertThat(response.getStatusCodeValue()).isEqualTo(502);
        }
    }
}
