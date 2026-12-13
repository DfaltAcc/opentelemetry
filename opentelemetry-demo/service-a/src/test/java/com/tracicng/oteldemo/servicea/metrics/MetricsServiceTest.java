package com.tracicng.oteldemo.servicea.metrics;

import io.opentelemetry.api.common.AttributeKey;
import io.opentelemetry.api.common.Attributes;
import io.opentelemetry.sdk.OpenTelemetrySdk;
import io.opentelemetry.sdk.metrics.SdkMeterProvider;
import io.opentelemetry.sdk.metrics.data.LongPointData;
import io.opentelemetry.sdk.metrics.data.MetricData;
import io.opentelemetry.sdk.testing.exporter.InMemoryMetricReader;
import net.jqwik.api.*;
import net.jqwik.api.constraints.IntRange;
import net.jqwik.api.lifecycle.AfterTry;
import net.jqwik.api.lifecycle.BeforeTry;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

class MetricsServiceTest {

    private InMemoryMetricReader metricReader;
    private MetricsService metricsService;
    private OpenTelemetrySdk sdk;

    @BeforeEach
    void setUp() {
        initSdk();
    }

    @AfterEach
    void tearDown() {
        closeSdk();
    }

    @BeforeTry
    void setUpTry() {
        initSdk();
    }

    @AfterTry
    void tearDownTry() {
        closeSdk();
    }

    private void initSdk() {
        metricReader = InMemoryMetricReader.create();
        SdkMeterProvider meterProvider = SdkMeterProvider.builder()
                .registerMetricReader(metricReader)
                .build();
        sdk = OpenTelemetrySdk.builder()
                .setMeterProvider(meterProvider)
                .buildAndRegisterGlobal();
        metricsService = new MetricsService();
    }

    private void closeSdk() {
        if (sdk != null) {
            sdk.close();
            io.opentelemetry.api.GlobalOpenTelemetry.resetForTest();
        }
    }

    // Feature: otel-poc, Property 3: Custom metric increments on every request
    // Validates: Requirements 3.1
    @Property(tries = 100)
    void property3_counterIncrementsExactlyNTimes(@ForAll @IntRange(min = 1, max = 50) int n) {
        for (int i = 0; i < n; i++) {
            metricsService.record("2xx");
        }
        long total = sumCounterValue("service_a.requests.total", "2xx");
        assertThat(total).isEqualTo(n);
    }

    // Feature: otel-poc, Property 4: Custom metric carries status attribute
    // Validates: Requirements 3.3
    @Property(tries = 100)
    void property4_counterCarriesStatusAttribute(
            @ForAll @From("statusGroups") String statusGroup) {
        metricsService.record(statusGroup);
        long value = sumCounterValue("service_a.requests.total", statusGroup);
        assertThat(value).isEqualTo(1);
    }

    @Provide
    Arbitrary<String> statusGroups() {
        return Arbitraries.of("2xx", "5xx");
    }

    private long sumCounterValue(String metricName, String statusGroup) {
        Collection<MetricData> metrics = metricReader.collectAllMetrics();
        Optional<MetricData> metric = metrics.stream()
                .filter(m -> m.getName().equals(metricName))
                .findFirst();
        if (metric.isEmpty()) return 0;
        AttributeKey<String> key = AttributeKey.stringKey("http.status_group");
        return metric.get().getLongSumData().getPoints().stream()
                .filter(p -> statusGroup.equals(p.getAttributes().get(key)))
                .mapToLong(LongPointData::getValue)
                .sum();
    }
}
