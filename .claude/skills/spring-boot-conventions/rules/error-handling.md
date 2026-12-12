# Error Handling & Problem Details

## RFC 9457 ProblemDetail (Spring Boot 3.2+)

Spring Boot 3.2+ automatically maps exceptions to RFC 9457 `ProblemDetail`. Use `@ControllerAdvice` for custom mappings.

## Global Exception Handler

```java
@ControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(EntityNotFoundException.class)
    public ProblemDetail handleNotFound(EntityNotFoundException ex, NativeWebRequest request) {
        ProblemDetail pd = ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, ex.getMessage());
        pd.setTitle("Resource Not Found");
        pd.setType(URI.create("https://physiocare.com/problems/resource-not-found"));
        pd.setProperty("resource", ex.getResourceName());
        pd.setProperty("identifier", ex.getIdentifier());
        log.warn("Resource not found: {} - {}", ex.getResourceName(), ex.getIdentifier());
        return pd;
    }

    @ExceptionHandler(ValidationException.class)
    public ProblemDetail handleValidation(ValidationException ex, NativeWebRequest request) {
        ProblemDetail pd = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, "Validation failed");
        pd.setTitle("Validation Error");
        pd.setType(URI.create("https://physiocare.com/problems/validation-error"));
        pd.setProperty("errors", ex.getErrors());
        log.warn("Validation failed: {}", ex.getErrors());
        return pd;
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ProblemDetail handleMethodValidation(MethodArgumentNotValidException ex, NativeWebRequest request) {
        ProblemDetail pd = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, "Validation failed");
        pd.setTitle("Validation Error");
        pd.setType(URI.create("https://physiocare.com/problems/validation-error"));
        Map<String, String> errors = ex.getBindingResult().getFieldErrors().stream()
                .collect(Collectors.toMap(
                        FieldError::getField,
                        FieldError::getDefaultMessage,
                        (a, b) -> a + "; " + b
                ));
        pd.setProperty("errors", errors);
        log.warn("Method validation failed: {}", errors);
        return pd;
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public ProblemDetail handleConstraintViolation(ConstraintViolationException ex, NativeWebRequest request) {
        ProblemDetail pd = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, "Constraint violation");
        pd.setTitle("Constraint Violation");
        pd.setType(URI.create("https://physiocare.com/problems/constraint-violation"));
        Map<String, String> errors = ex.getConstraintViolations().stream()
                .collect(Collectors.toMap(
                        cv -> cv.getPropertyPath().toString(),
                        ConstraintViolation::getMessage
                ));
        pd.setProperty("errors", errors);
        return pd;
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ProblemDetail handleForbidden(AccessDeniedException ex, NativeWebRequest request) {
        ProblemDetail pd = ProblemDetail.forStatusAndDetail(HttpStatus.FORBIDDEN, "Access denied");
        pd.setTitle("Forbidden");
        pd.setType(URI.create("https://physiocare.com/problems/forbidden"));
        log.warn("Access denied: {}", ex.getMessage());
        return pd;
    }

    @ExceptionHandler(AuthenticationException.class)
    public ProblemDetail handleUnauthorized(AuthenticationException ex, NativeWebRequest request) {
        ProblemDetail pd = ProblemDetail.forStatusAndDetail(HttpStatus.UNAUTHORIZED, "Authentication required");
        pd.setTitle("Unauthorized");
        pd.setType(URI.create("https://physiocare.com/problems/unauthorized"));
        return pd;
    }

    @ExceptionHandler(OptimisticLockingFailureException.class)
    public ProblemDetail handleOptimisticLock(OptimisticLockingFailureException ex, NativeWebRequest request) {
        ProblemDetail pd = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, "Resource was modified by another request");
        pd.setTitle("Conflict");
        pd.setType(URI.create("https://physiocare.com/problems/optimistic-lock"));
        pd.setProperty("retry", true);
        log.warn("Optimistic lock conflict: {}", ex.getMessage());
        return pd;
    }

    @ExceptionHandler(PessimisticLockingFailureException.class)
    public ProblemDetail handlePessimisticLock(PessimisticLockingFailureException ex, NativeWebRequest request) {
        ProblemDetail pd = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, "Resource is locked, please retry");
        pd.setTitle("Conflict");
        pd.setType(URI.create("https://physiocare.com/problems/pessimistic-lock"));
        pd.setProperty("retry", true);
        log.warn("Pessimistic lock conflict: {}", ex.getMessage());
        return pd;
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ProblemDetail handleDataIntegrity(DataIntegrityViolationException ex, NativeWebRequest request) {
        Throwable cause = ex.getMostSpecificCause();
        ProblemDetail pd = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, "Data integrity violation");
        pd.setTitle("Conflict");
        pd.setType(URI.create("https://physiocare.com/problems/data-integrity"));

        if (cause instanceof ConstraintViolationException cve) {
            String constraint = cve.getConstraintName();
            pd.setProperty("constraint", constraint);
            if (constraint != null && constraint.contains("unique")) {
                pd.setDetail("A record with this value already exists");
            }
        }
        log.error("Data integrity violation: {}", cause.getMessage());
        return pd;
    }

    @ExceptionHandler(BusinessRuleViolationException.class)
    public ProblemDetail handleBusinessRule(BusinessRuleViolationException ex, NativeWebRequest request) {
        ProblemDetail pd = ProblemDetail.forStatusAndDetail(HttpStatus.UNPROCESSABLE_ENTITY, ex.getMessage());
        pd.setTitle("Business Rule Violation");
        pd.setType(URI.create("https://physiocare.com/problems/business-rule"));
        pd.setProperty("ruleCode", ex.getRuleCode());
        log.warn("Business rule violated: {} - {}", ex.getRuleCode(), ex.getMessage());
        return pd;
    }

    @ExceptionHandler(PackageExhaustedException.class)
    public ProblemDetail handlePackageExhausted(PackageExhaustedException ex, NativeWebRequest request) {
        ProblemDetail pd = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, ex.getMessage());
        pd.setTitle("Package Exhausted");
        pd.setType(URI.create("https://physiocare.com/problems/package-exhausted"));
        pd.setProperty("packageId", ex.getPackageId());
        pd.setProperty("remainingSessions", 0);
        log.warn("Package exhausted: {}", ex.getPackageId());
        return pd;
    }

    @ExceptionHandler(Exception.class)
    public ProblemDetail handleGeneric(Exception ex, NativeWebRequest request) {
        log.error("Unhandled exception", ex);
        ProblemDetail pd = ProblemDetail.forStatusAndDetail(HttpStatus.INTERNAL_SERVER_ERROR, "An unexpected error occurred");
        pd.setTitle("Internal Server Error");
        pd.setType(URI.create("https://physiocare.com/problems/internal-error"));
        pd.setProperty("traceId", getTraceId(request));
        return pd;
    }

    private String getTraceId(NativeWebRequest request) {
        return request.getHeader("X-Request-ID") != null
                ? request.getHeader("X-Request-ID")
                : UUID.randomUUID().toString();
    }
}
```

## Custom Exception Classes

```java
public class EntityNotFoundException extends RuntimeException {
    private final String resourceName;
    private final Object identifier;

    public EntityNotFoundException(String resourceName, Object identifier) {
        super(resourceName + " not found with identifier: " + identifier);
        this.resourceName = resourceName;
        this.identifier = identifier;
    }

    public String getResourceName() { return resourceName; }
    public Object getIdentifier() { return identifier; }
}

public class ValidationException extends RuntimeException {
    private final Map<String, String> errors;

    public ValidationException(String message, Map<String, String> errors) {
        super(message);
        this.errors = errors;
    }

    public Map<String, String> getErrors() { return errors; }
}

public class BusinessRuleViolationException extends RuntimeException {
    private final String ruleCode;

    public BusinessRuleViolationException(String ruleCode, String message) {
        super(message);
        this.ruleCode = ruleCode;
    }

    public String getRuleCode() { return ruleCode; }
}

public class PackageExhaustedException extends RuntimeException {
    private final Long packageId;

    public PackageExhaustedException(Long packageId, String message) {
        super(message);
        this.packageId = packageId;
    }

    public Long getPackageId() { return packageId; }
}
```

## Service-Level Validation

```java
@Service
@RequiredArgsConstructor
public class AppointmentService {

    private final AppointmentRepository appointmentRepository;
    private final PatientRepository patientRepository;
    private final TherapistRepository therapistRepository;

    @Transactional
    public AppointmentDTO create(AppointmentCreateDTO dto) {
        // Validate patient exists and is active
        Patient patient = patientRepository.findById(dto.patientId())
                .orElseThrow(() -> new EntityNotFoundException("Patient", dto.patientId()));
        if (patient.getStatus() != PatientStatus.ACTIVE) {
            throw new BusinessRuleViolationException("PATIENT_INACTIVE",
                    "Cannot schedule appointment for inactive patient");
        }

        // Validate therapist exists and is available
        Therapist therapist = therapistRepository.findById(dto.therapistId())
                .orElseThrow(() -> new EntityNotFoundException("Therapist", dto.therapistId()));

        // Check for conflicts
        boolean conflict = appointmentRepository.existsByTherapistIdAndTimeOverlap(
                dto.therapistId(), dto.startTime(), dto.endTime());
        if (conflict) {
            throw new BusinessRuleViolationException("THERAPIST_CONFLICT",
                    "Therapist has overlapping appointment at this time");
        }

        // Check daily session limit
        long todayCount = appointmentRepository.countByTherapistIdAndDate(
                dto.therapistId(), dto.startTime().toLocalDate());
        if (todayCount >= therapist.getMaxSessionsPerDay()) {
            throw new BusinessRuleViolationException("DAILY_LIMIT_EXCEEDED",
                    "Therapist has reached maximum sessions for the day");
        }

        // Create appointment
        Appointment appointment = appointmentMapper.toEntity(dto);
        appointment.setAppointmentId(AppointmentIdGenerator.generate());
        appointment.setStatus(AppointmentStatus.SCHEDULED);
        return appointmentMapper.toDTO(appointmentRepository.save(appointment));
    }
}
```

## Validation in DTOs

```java
public record AppointmentCreateDTO(
    @NotNull Long patientId,
    @NotNull Long therapistId,
    @NotNull @Future LocalDateTime startTime,
    @NotNull @Future LocalDateTime endTime,
    AppointmentType type,
    Boolean isHomeVisit,
    HomeVisitDetailsDTO homeVisitDetails,
    String notes
) {
    // Cross-field validation in service, not here
}

public record HomeVisitDetailsDTO(
    @NotBlank String addressLine1,
    String addressLine2,
    @NotBlank String city,
    @NotBlank String state,
    @NotBlank @Pattern(regexp = "^\\d{6}$") String pincode,
    String landmark,
    @DecimalMin("0.1") @DecimalMax("100") Double travelDistanceKm,
    @DecimalMin("0") Double travelCharge,
    @Min(0) @Max(120) Integer travelBufferMinutes
) {}
```

## ProblemDetail Response Examples

### 404 Not Found
```json
{
  "type": "https://physiocare.com/problems/resource-not-found",
  "title": "Resource Not Found",
  "status": 404,
  "detail": "Patient not found with identifier: 999",
  "instance": "/api/v1/patients/999",
  "resource": "Patient",
  "identifier": 999,
  "traceId": "a1b2c3d4-e5f6-7890-abcd-ef1234567890"
}
```

### 400 Validation Error
```json
{
  "type": "https://physiocare.com/problems/validation-error",
  "title": "Validation Error",
  "status": 400,
  "detail": "Validation failed",
  "instance": "/api/v1/appointments",
  "errors": {
    "startTime": "must be a future date",
    "patientId": "must not be null"
  },
  "traceId": "a1b2c3d4-e5f6-7890-abcd-ef1234567890"
}
```

### 409 Conflict (Optimistic Lock)
```json
{
  "type": "https://physiocare.com/problems/optimistic-lock",
  "title": "Conflict",
  "status": 409,
  "detail": "Resource was modified by another request",
  "instance": "/api/v1/patients/1",
  "retry": true,
  "traceId": "a1b2c3d4-e5f6-7890-abcd-ef1234567890"
}
```

### 422 Business Rule Violation
```json
{
  "type": "https://physiocare.com/problems/business-rule",
  "title": "Business Rule Violation",
  "status": 422,
  "detail": "Cannot schedule appointment for inactive patient",
  "instance": "/api/v1/appointments",
  "ruleCode": "PATIENT_INACTIVE",
  "traceId": "a1b2c3d4-e5f6-7890-abcd-ef1234567890"
}
```

## Logging Correlation IDs

Add trace ID to all logs via MDC filter:

```java
@Component
public class TraceIdFilter extends OncePerRequestFilter {

    private static final String TRACE_ID_HEADER = "X-Request-ID";

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        String traceId = request.getHeader(TRACE_ID_HEADER);
        if (traceId == null || traceId.isBlank()) {
            traceId = UUID.randomUUID().toString();
        }
        MDC.put("traceId", traceId);
        response.setHeader(TRACE_ID_HEADER, traceId);
        try {
            filterChain.doFilter(request, response);
        } finally {
            MDC.remove("traceId");
        }
    }
}
```

Configure in logback-spring.xml:

```xml
<pattern>%d{yyyy-MM-dd HH:mm:ss.SSS} [%thread] %-5level %logger{36} - [%X{traceId}] %msg%n</pattern>
```
