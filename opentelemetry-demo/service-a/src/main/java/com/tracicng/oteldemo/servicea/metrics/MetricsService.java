package com.tracicng.oteldemo.servicea.metrics;

import io.opentelemetry.api.GlobalOpenTelemetry;
import io.opentelemetry.api.common.AttributeKey;
import io.opentelemetry.api.common.Attributes;
import io.opentelemetry.api.metrics.LongCounter;
import io.opentelemetry.api.metrics.Meter;
import org.springframework.stereotype.Service;

@Service
public class MetricsService {

    private static final AttributeKey<String> STATUS_GROUP_KEY =
            AttributeKey.stringKey("http.status_group");

    private final LongCounter requestsTotal;

    public MetricsService() {
        Meter meter = GlobalOpenTelemetry.getMeter("service-a");
        this.requestsTotal = meter
                .counterBuilder("service_a.requests.total")
                .setDescription("Total number of requests handled by Service A")
                .setUnit("1")
                .build();
    }

    public void record(String statusGroup) {
        requestsTotal.add(1, Attributes.of(STATUS_GROUP_KEY, statusGroup));
    }
}
