# Spring Boot Observability - Actuator, OpenTelemetry, Structured Logging

## Overview

This skill defines observability patterns for the PhysioCare Spring Boot 4.x application, covering Actuator endpoints, OpenTelemetry integration, structured JSON logging with correlation IDs, and health/metrics exposure for Kubernetes.

## Spring Boot Actuator Configuration

### Maven Dependencies

```xml
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-actuator</artifactId>
</dependency>
<dependency>
    <groupId>io.micrometer</groupId>
    <artifactId>micrometer-registry-prometheus</artifactId>
</dependency>
<dependency>
    <groupId>io.opentelemetry</groupId>
    <artifactId>opentelemetry-sdk</artifactId>
</dependency>
<dependency>
    <groupId>io.opentelemetry</groupId>
    <artifactId>opentelemetry-exporter-otlp</artifactId>
</dependency>
```

### Application Properties

```yaml
management:
  endpoints:
    web:
      exposure:
        include: health,info,metrics,prometheus,loggers,httptrace,threaddump,heapdump
      base-path: /actuator
  endpoint:
    health:
      show-details: when-authorized
      probes:
        enabled: true
    metrics:
      enabled: true
    prometheus:
      enabled: true
  metrics:
    tags:
      application: ${spring.application.name}
      environment: ${spring.profiles.active:default}
    distribution:
      percentiles-histogram:
        http.server.requests: true
      percentiles:
        http.server.requests: 0.5,0.95,0.99
      sla:
        http.server.requests: 100ms,500ms,1s,2s

spring:
  application:
    name: physiocare-api
```

## Health Indicators

### Custom Health Indicator for Database Connectivity

```java
@Component
@RequiredArgsConstructor
public class DatabaseHealthIndicator implements HealthIndicator {

    private final DataSource dataSource;

    @Override
    public Health health() {
        try (Connection conn = dataSource.getConnection()) {
            if (conn.isValid(2)) {
                return Health.up()
                        .withDetail("database", "MySQL")
                        .withDetail("validationQuery", "SELECT 1")
                        .build();
            }
        } catch (SQLException ex) {
            return Health.down()
                    .withDetail("error", ex.getMessage())
                    .withException(ex)
                    .build();
        }
        return Health.down().withDetail("error", "Connection validation failed").build();
    }
}
```

### Custom Health Indicator for External Services

```java
@Component
@RequiredArgsConstructor
public class ExternalServiceHealthIndicator implements HealthIndicator {

    private final RestClient restClient;

    @Override
    public Health health() {
        try {
            restClient.get()
                    .uri("https://api.payment-gateway.com/health")
                    .retrieve()
                    .toBodilessEntity();
            return Health.up()
                    .withDetail("paymentGateway", "reachable")
                    .build();
        } catch (Exception ex) {
            return Health.down()
                    .withDetail("paymentGateway", "unreachable")
                    .withException(ex)
                    .build();
        }
    }
}
```

## OpenTelemetry Configuration

### OpenTelemetry Java Agent (Recommended)

Add to startup command:
```bash
-javaagent:opentelemetry-javaagent.jar \
-Dotel.service.name=physiocare-api \
-Dotel.exporter.otlp.endpoint=http://otel-collector:4317 \
-Dotel.exporter.otlp.protocol=grpc \
-Dotel.resource.attributes=deployment.environment=prod,service.namespace=physiocare \
-Dotel.instrumentation.spring-web.enabled=true \
-Dotel.instrumentation.jdbc.enabled=true \
-Dotel.instrumentation.httpclient.enabled=true
```

### Programmatic Configuration (Alternative)

```java
@Configuration
public class OpenTelemetryConfig {

    @Bean
    public OpenTelemetry openTelemetry() {
        return OpenTelemetrySdk.builder()
                .setResource(Resource.getDefault()
                        .merge(Resource.create(Attributes.of(
                                AttributeKey.stringKey("service.name"), "physiocare-api",
                                AttributeKey.stringKey("deployment.environment"), "prod"))))
                .addSpanProcessor(BatchSpanProcessor.builder(
                        OtlpGrpcSpanExporter.builder()
                                .setEndpoint("http://otel-collector:4317")
                                .build())
                        .build())
                .build();
    }

    @Bean
    public MeterProvider meterProvider(OpenTelemetry openTelemetry) {
        return openTelemetry.getMeterProviderBuilder()
                .addMetricReader(PrometheusMeterReader.builder().build())
                .build();
    }
}
```

## Structured JSON Logging

### Logback Configuration (logback-spring.xml)

```xml
<?xml version="1.0" encoding="UTF-8"?>
<configuration>
    <springProperty scope="context" name="appName" source="spring.application.name"/>
    <springProperty scope="context" name="profile" source="spring.profiles.active"/>

    <appender name="CONSOLE" class="ch.qos.logback.core.ConsoleAppender">
        <encoder class="net.logstash.logback.encoder.LogstashEncoder">
            <customFields>{"application":"${appName}","profile":"${profile}"}</customFields>
            <fieldNames>
                <timestamp>@timestamp</timestamp>
                <level>[level]</level>
                <logger>logger</logger>
                <message>message</message>
                <thread>thread</thread>
                <mdc>mdc</mdc>
            </fieldNames>
        </encoder>
    </appender>

    <appender name="FILE" class="ch.qos.logback.core.rolling.RollingFileAppender">
        <file>logs/${appName}.json</file>
        <rollingPolicy class="ch.qos.logback.core.rolling.TimeBasedRollingPolicy">
            <fileNamePattern>logs/${appName}.%d{yyyy-MM-dd}.%i.json.gz</fileNamePattern>
            <maxFileSize>100MB</maxFileSize>
            <maxHistory>30</maxHistory>
            <totalSizeCap>3GB</totalSizeCap>
        </rollingPolicy>
        <encoder class="net.logstash.logback.encoder.LogstashEncoder">
            <customFields>{"application":"${appName}","profile":"${profile}"}</customFields>
        </encoder>
    </appender>

    <root level="INFO">
        <appender-ref ref="CONSOLE"/>
        <appender-ref ref="FILE"/>
    </root>

    <logger name="org.hibernate.SQL" level="DEBUG"/>
    <logger name="org.hibernate.type.descriptor.sql.BasicBinder" level="TRACE"/>
    <logger name="com.physiocare" level="DEBUG"/>
</configuration>
```

### MDC Filter for Correlation IDs

```java
@Component
public class CorrelationIdFilter implements Filter {

    private static final String CORRELATION_ID_HEADER = "X-Correlation-ID";
    private static final String CORRELATION_ID_MDC_KEY = "correlationId";

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest httpRequest = (HttpServletRequest) request;
        HttpServletResponse httpResponse = (HttpServletResponse) response;

        String correlationId = httpRequest.getHeader(CORRELATION_ID_HEADER);
        if (correlationId == null || correlationId.isBlank()) {
            correlationId = UUID.randomUUID().toString();
        }

        MDC.put(CORRELATION_ID_MDC_KEY, correlationId);
        httpResponse.setHeader(CORRELATION_ID_HEADER, correlationId);

        try {
            chain.doFilter(request, response);
        } finally {
            MDC.remove(CORRELATION_ID_MDC_KEY);
        }
    }
}
```

### Structured Logging in Services

```java
@Service
@RequiredArgsConstructor
@Slf4j
public class AppointmentService {

    private final AppointmentRepository appointmentRepository;

    @Transactional
    public AppointmentDTO create(AppointmentCreateDTO dto) {
        log.info("Creating appointment", Map.of(
            "patientId", dto.patientId(),
            "therapistId", dto.therapistId(),
            "startTime", dto.startTime(),
            "serviceType", dto.serviceType()
        ));

        try {
            Appointment appointment = appointmentMapper.toEntity(dto);
            appointment.setAppointmentId(AppointmentIdGenerator.generate());
            Appointment saved = appointmentRepository.save(appointment);

            log.info("Appointment created successfully", Map.of(
                "appointmentId", saved.getAppointmentId(),
                "internalId", saved.getId()
            ));

            return appointmentMapper.toDTO(saved);
        } catch (DataIntegrityViolationException ex) {
            log.error("Failed to create appointment - data integrity violation", Map.of(
                "patientId", dto.patientId(),
                "error", ex.getMessage()
            ), ex);
            throw new BusinessRuleViolationException("APPOINTMENT_CONFLICT", "Time slot unavailable");
        }
    }
}
```

## Custom Metrics

### Business Metrics with Micrometer

```java
@Component
@RequiredArgsConstructor
public class BusinessMetrics {

    private final MeterRegistry meterRegistry;
    private final Counter appointmentsCreated;
    private final Counter appointmentsCompleted;
    private final Counter packagesPurchased;
    private final Counter sessionsDeducted;
    private final Timer appointmentCreationTimer;
    private final Timer packageDeductionTimer;

    public BusinessMetrics(MeterRegistry meterRegistry) {
        this.meterRegistry = meterRegistry;
        this.appointmentsCreated = Counter.builder("physiocare.appointments.created")
                .description("Total appointments created")
                .register(meterRegistry);
        this.appointmentsCompleted = Counter.builder("physiocare.appointments.completed")
                .description("Total appointments completed")
                .register(meterRegistry);
        this.packagesPurchased = Counter.builder("physiocare.packages.purchased")
                .description("Total packages purchased")
                .register(meterRegistry);
        this.sessionsDeducted = Counter.builder("physiocare.sessions.deducted")
                .description("Total package sessions deducted")
                .register(meterRegistry);
        this.appointmentCreationTimer = Timer.builder("physiocare.appointment.creation.duration")
                .description("Appointment creation latency")
                .register(meterRegistry);
        this.packageDeductionTimer = Timer.builder("physiocare.package.deduction.duration")
                .description("Package session deduction latency")
                .register(meterRegistry);
    }

    public void recordAppointmentCreated() {
        appointmentsCreated.increment();
    }

    public void recordAppointmentCompleted() {
        appointmentsCompleted.increment();
    }

    public void recordPackagePurchased() {
        packagesPurchased.increment();
    }

    public void recordSessionDeducted() {
        sessionsDeducted.increment();
    }

    public <T> T timeAppointmentCreation(Supplier<T> supplier) {
        return appointmentCreationTimer.record(supplier);
    }

    public <T> T timePackageDeduction(Supplier<T> supplier) {
        return packageDeductionTimer.record(supplier);
    }
}
```

### Usage in Service

```java
@Service
@RequiredArgsConstructor
@Transactional
public class AppointmentService {

    private final BusinessMetrics businessMetrics;

    public AppointmentDTO create(AppointmentCreateDTO dto) {
        return businessMetrics.timeAppointmentCreation(() -> {
            AppointmentDTO result = doCreate(dto);
            businessMetrics.recordAppointmentCreated();
            return result;
        });
    }

    public AppointmentDTO completeSession(Long appointmentId, SessionCompletionDTO dto) {
        return businessMetrics.timePackageDeduction(() -> {
            AppointmentDTO result = doCompleteSession(appointmentId, dto);
            businessMetrics.recordAppointmentCompleted();
            if (dto.billingMode() == BillingMode.PACKAGE_DEDUCTION) {
                businessMetrics.recordSessionDeducted();
            }
            return result;
        });
    }
}
```

## Distributed Tracing Context Propagation

### W3C TraceContext Propagation

```java
@Configuration
public class TracingConfig {

    @Bean
    public RestClientCustomizer tracingCustomizer() {
        return restClientBuilder -> restClientBuilder
                .requestInterceptor((request, body, execution) -> {
                    // Propagate trace context headers
                    Span currentSpan = Span.current();
                    if (currentSpan != null && currentSpan.getSpanContext().isValid()) {
                        request.getHeaders().add("traceparent", currentSpan.getSpanContext().toTraceParent());
                    }
                    return execution.execute(request, body);
                });
    }
}
```

## Kubernetes Probes

### Liveness and Readiness Endpoints

```yaml
management:
  endpoint:
    health:
      probes:
        enabled: true
  health:
    livenessstate:
      enabled: true
    readinessstate:
      enabled: true
```

### Deployment Configuration

```yaml
livenessProbe:
  httpGet:
    path: /actuator/health/liveness
    port: 8080
  initialDelaySeconds: 60
  periodSeconds: 30
  timeoutSeconds: 5
  failureThreshold: 3

readinessProbe:
  httpGet:
    path: /actuator/health/readiness
    port: 8080
  initialDelaySeconds: 30
  periodSeconds: 10
  timeoutSeconds: 3
  failureThreshold: 3

startupProbe:
  httpGet:
    path: /actuator/health/liveness
    port: 8080
  initialDelaySeconds: 10
  periodSeconds: 10
  timeoutSeconds: 5
  failureThreshold: 30
```

## Audit Logging

### Audit Event Entity

```java
@Entity
@Table(name = "audit_events", indexes = {
    @Index(name = "idx_audit_correlation", columnList = "correlation_id"),
    @Index(name = "idx_audit_user_time", columnList = "user_id, created_at"),
    @Index(name = "idx_audit_entity", columnList = "entity_type, entity_id")
})
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class AuditEvent {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "correlation_id", length = 36)
    private String correlationId;

    @Column(name = "user_id")
    private Long userId;

    @Column(name = "username", length = 100)
    private String username;

    @Column(name = "action", length = 50, nullable = false)
    private String action; // CREATE, UPDATE, DELETE, VIEW, EXPORT

    @Column(name = "entity_type", length = 50, nullable = false)
    private String entityType; // Patient, Appointment, Invoice, Package

    @Column(name = "entity_id")
    private Long entityId;

    @Column(name = "entity_identifier", length = 100) // Business ID like PAT-2024-0001
    private String entityIdentifier;

    @Column(name = "old_values", columnDefinition = "JSON")
    private String oldValues;

    @Column(name = "new_values", columnDefinition = "JSON")
    private String newValues;

    @Column(name = "ip_address", length = 45)
    private String ipAddress;

    @Column(name = "user_agent", length = 500)
    private String userAgent;

    @CreatedDate
    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;
}
```

### Audit Service

```java
@Service
@RequiredArgsConstructor
public class AuditService {

    private final AuditEventRepository auditRepository;
    private final ObjectMapper objectMapper;

    @Async
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void logEvent(String action, Object entity, Object oldEntity, String correlationId) {
        try {
            String entityType = entity.getClass().getSimpleName();
            Long entityId = extractId(entity);
            String entityIdentifier = extractBusinessIdentifier(entity);

            AuditEvent event = AuditEvent.builder()
                    .correlationId(correlationId)
                    .userId(SecurityContextHelper.getCurrentUserId())
                    .username(SecurityContextHelper.getCurrentUsername())
                    .action(action)
                    .entityType(entityType)
                    .entityId(entityId)
                    .entityIdentifier(entityIdentifier)
                    .oldValues(oldEntity != null ? objectMapper.writeValueAsString(oldEntity) : null)
                    .newValues(objectMapper.writeValueAsString(entity))
                    .ipAddress(SecurityContextHelper.getClientIp())
                    .userAgent(SecurityContextHelper.getUserAgent())
                    .build();

            auditRepository.save(event);
        } catch (Exception ex) {
            // Log audit failure but don't break the main flow
            log.error("Failed to write audit event", ex);
        }
    }
}
```

## Log Aggregation Patterns

### Key Log Fields for Querying

| Field | Description | Example |
|-------|-------------|---------|
| `@timestamp` | ISO 8601 timestamp | `2024-01-15T10:30:45.123Z` |
| `level` | Log level | `INFO`, `ERROR`, `WARN` |
| `logger` | Logger name | `com.physiocare.service.AppointmentService` |
| `message` | Human-readable message | `Appointment created successfully` |
| `correlationId` | Request trace ID | `a1b2c3d4-e5f6-7890-abcd-ef1234567890` |
| `userId` | Authenticated user ID | `42` |
| `action` | Business action | `CREATE`, `COMPLETE_SESSION` |
| `entityType` | Domain entity | `Appointment` |
| `entityId` | Database PK | `123` |
| `entityIdentifier` | Business ID | `APT-20240115-001` |
| `duration_ms` | Operation latency | `45` |

### Example Log Queries (Kibana/Datadog/Grafana Loki)

```bash
# All errors for a specific correlation ID
{correlationId="a1b2c3d4-e5f6-7890-abcd-ef1234567890"} | level="ERROR"

# Slow appointment creation (>500ms)
{duration_ms>500, action="CREATE", entityType="Appointment"}

# Failed package deductions
{action="DEDUCT_SESSION", level="ERROR"}

# Audit trail for patient
{entityType="Patient", entityIdentifier="PHY-2024-0001"}

# User activity
{userId=42, @timestamp>="2024-01-15T00:00:00Z"}
```

## Anti-Patterns to Avoid

| Anti-Pattern | Solution |
|--------------|----------|
| `System.out.println` / `Logger.info("msg " + var)` | Use structured logging with key-value pairs |
| Missing correlation IDs | Always propagate `X-Correlation-ID` header |
| Logging sensitive data (passwords, tokens) | Use `@JsonIgnore` or custom `LogMaskingSerializer` |
| No log levels in production | Set root to `INFO`, debug packages to `DEBUG` |
| Unbounded log file growth | Configure `RollingFileAppender` with size/time limits |
| Blocking logging in hot paths | Use `@Async` for audit logging, async appenders |

## Testing Observability

```java
@SpringBootTest
@Testcontainers
class ObservabilityIntegrationTest {

    @Container
    static MySQLContainer<?> mysql = new MySQLContainer<>("mysql:8.0");

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private MeterRegistry meterRegistry;

    @Test
    void actuatorHealthEndpointReturnsUp() throws Exception {
        mockMvc.perform(get("/actuator/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));
    }

    @Test
    void prometheusMetricsExposed() throws Exception {
        mockMvc.perform(get("/actuator/prometheus"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("http_server_requests_seconds_count")));
    }

    @Test
    void businessMetricsRecorded() {
        // Given
        Counter counter = meterRegistry.counter("physiocare.appointments.created");
        double before = counter.count();

        // When
        appointmentService.create(validDto());

        // Then
        assertThat(counter.count()).isEqualTo(before + 1);
    }

    @Test
    void correlationIdPropagatedInLogs() throws Exception {
        // Configure LogCaptor or use TestAppender
        String correlationId = "test-correlation-123";

        mockMvc.perform(post("/api/v1/appointments")
                        .header("X-Correlation-ID", correlationId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validDto())))
                .andExpect(status().isCreated())
                .andExpect(header().string("X-Correlation-ID", correlationId));
    }
}
```