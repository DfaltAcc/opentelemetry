# OpenTelemetry POC — Distributed Tracing with Java Spring Boot

This POC demonstrates end-to-end distributed observability using OpenTelemetry across two communicating Java Spring Boot services. A single HTTP request produces a distributed trace visible in Jaeger, a custom metric emitted by the OTel SDK, and correlated logs that include the active trace ID and span ID.

---

## Why OpenTelemetry

In a distributed system, a single user-facing request can touch many services. Without a common observability standard, each service logs and reports metrics in its own format, making it nearly impossible to trace a request end-to-end or correlate a log line to the span that produced it.

OpenTelemetry solves this by providing a vendor-neutral, open-source framework for capturing **traces**, **metrics**, and **logs** in a consistent format. The Java Agent handles instrumentation automatically at the JVM level — no code changes required — while the SDK allows user-defined signals like custom metrics.

---

## What this POC shows

- A distributed trace spanning two services (Service A → Service B), linked by the W3C `traceparent` header
- Auto-instrumentation via the OTel Java Agent — no manual span creation needed
- A custom `LongCounter` metric (`service_a.requests.total`) emitted via the OTel SDK Metrics API
- Structured logs with `trace_id` and `span_id` injected automatically by the agent into Logback MDC
- Deliberate fault scenarios (slow response, runtime error) that surface as elevated span durations and ERROR status in Jaeger

---

## Prerequisites

- Docker and Docker Compose
- Java 17
- Maven 3.9+

---

## Run the POC

```bash
cd java-demo-main/opentelemetry-demo
docker-compose up --build
```

All four containers start: `service-a`, `service-b`, `otel-collector`, and `jaeger`.

---

## Endpoints

### Service A (port 8080)

| Endpoint        | Description                                              |
|-----------------|----------------------------------------------------------|
| `GET /api/hello` | Calls Service B `/api/ping`, records custom metric      |
| `GET /api/slow`  | Calls Service B `/api/slow` — triggers slow scenario    |
| `GET /api/error` | Calls Service B `/api/error` — triggers error scenario  |

### Service B (port 8081)

| Endpoint        | Description                                              |
|-----------------|----------------------------------------------------------|
| `GET /api/ping`  | Returns `{"message":"pong","service":"service-b"}`      |
| `GET /api/slow`  | Sleeps 2500ms then returns `{"message":"slow response"}`|
| `GET /api/error` | Throws `RuntimeException`, returns HTTP 500             |

---

## Trigger traces

```bash
# Happy path — distributed trace across both services
curl http://localhost:8080/api/hello

# Slow scenario — span duration >= 2500ms visible in Jaeger
curl http://localhost:8080/api/slow

# Error scenario — ERROR span status visible in Jaeger
curl http://localhost:8080/api/error
```

---

## View traces in Jaeger

Open [http://localhost:16686](http://localhost:16686), select **service-a** from the service dropdown, and click **Find Traces**.

- For `hello`: you will see a root span in service-a with a child span in service-b — both share the same Trace ID.
- For `slow`: the service-b span duration will be >= 2500ms.
- For `error`: the service-b span and the service-a client span will show ERROR status with a descriptive message.

---

## Run unit tests

From the `java-demo-main/opentelemetry-demo/` directory:

```bash
# Service A
mvn -f service-a/pom.xml test

# Service B
mvn -f service-b/pom.xml test
```

Tests cover all controller and service layer methods. Target coverage is >90% line coverage across all application classes.

---

## Project structure

```
opentelemetry-demo/
├── service-a/               # Upstream service (port 8080), custom metric
│   ├── Dockerfile
│   ├── pom.xml
│   └── src/
├── service-b/               # Downstream service (port 8081), agent-only
│   ├── Dockerfile
│   ├── pom.xml
│   └── src/
├── otel-collector-config.yml
└── docker-compose.yml
```
