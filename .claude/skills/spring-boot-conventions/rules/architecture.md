# Architecture & Component Structure

## Layered Architecture (Default)

Follow the standard Spring Boot layered architecture unless the project's CLAUDE.md or AGENTS.md explicitly declares a CQRS or Event Sourcing style.

```
src/main/java/com/physiocare/
├── config/              # @Configuration classes (Security, Web, JPA, OpenAPI)
├── controller/          # REST Controllers (@RestController) - HTTP layer only
├── service/             # Business logic (@Service) - transactional boundaries
├── repository/          # Spring Data JPA interfaces (JpaRepository)
├── entity/              # JPA @Entity classes (domain models)
├── dto/                 # Java records for request/response DTOs
├── exception/           # @ControllerAdvice + custom exceptions
├── mapper/              # MapStruct mappers or manual DTO ↔ Entity conversion
├── security/            # JWT filter, token provider, security config
└── util/                # Shared utilities (ID generators, date helpers)
```

## Controller Responsibilities

Controllers are thin HTTP adapters. They:
- Accept and validate request DTOs (JSR-380 `@Valid` on method params)
- Delegate to service layer
- Return appropriate HTTP responses
- Do NOT contain business logic, complex mappings, or transaction management

```java
@RestController
@RequestMapping("/api/v1/patients")
@RequiredArgsConstructor  // Only on config/classes, not domain
@Tag(name = "Patients", description = "Patient EMR endpoints")
public class PatientController {

    private final PatientService patientService;

    @GetMapping
    @PreAuthorize("hasAuthority('PATIENT_READ')")
    public ResponseEntity<Page<PatientListItemDTO>> list(
            @ParameterObject PatientFilterDTO filter,
            @ParameterObject Pageable pageable) {
        return ResponseEntity.ok(patientService.findAll(filter, pageable));
    }

    @PostMapping
    @PreAuthorize("hasAuthority('PATIENT_CREATE')")
    public ResponseEntity<PatientDTO> create(@Valid @RequestBody PatientCreateDTO dto) {
        return ResponseEntity.status(HttpStatus.CREATED).body(patientService.create(dto));
    }
}
```

## Service Layer Responsibilities

Services contain business logic and define transaction boundaries.

```java
@Service
@RequiredArgsConstructor
@Transactional  // Class-level: all public methods transactional
public class PatientService {

    private final PatientRepository patientRepository;
    private final PatientMapper patientMapper;
    private final AuditService auditService;

    @Transactional(readOnly = true)
    public Page<PatientListItemDTO> findAll(PatientFilterDTO filter, Pageable pageable) {
        return patientRepository.findAll(PatientSpecification.from(filter), pageable)
                .map(patientMapper::toListItemDTO);
    }

    public PatientDTO create(PatientCreateDTO dto) {
        Patient patient = patientMapper.toEntity(dto);
        patient.setPatientUid(PatientUidGenerator.generate());
        Patient saved = patientRepository.save(patient);
        auditService.log("PATIENT_CREATED", saved.getId());
        return patientMapper.toDTO(saved);
    }
}
```

## Repository Layer

Extend `JpaRepository<Entity, ID>` with custom query methods. Use `@Query` with JPQL or native SQL only when necessary. Keep native queries database-agnostic (ANSI SQL).

```java
public interface PatientRepository extends JpaRepository<Patient, Long> {

    Optional<Patient> findByPatientUid(String patientUid);

    @Query("SELECT p FROM Patient p WHERE p.status = :status AND p.clinicId = :clinicId")
    Page<Patient> findByStatusAndClinicId(PatientStatus status, Long clinicId, Pageable pageable);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT p FROM PatientPackage pp JOIN pp.patient p WHERE pp.id = :packageId")
    Optional<Patient> findPatientByPackageIdWithLock(@Param("packageId") Long packageId);
}
```

## Mapper Pattern

Use MapStruct for DTO ↔ Entity mapping, or manual mappers for simple cases.

```java
@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.IGNORE)
public interface PatientMapper {

    PatientDTO toDTO(Patient entity);
    PatientListItemDTO toListItemDTO(Patient entity);
    Patient toEntity(PatientCreateDTO dto);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "patientUid", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    void updateEntityFromDTO(PatientUpdateDTO dto, @MappingTarget Patient entity);
}
```

## Configuration Classes

Keep configuration in dedicated `@Configuration` classes under `config/`.

```java
@Configuration
@EnableJpaAuditing
@EnableTransactionManagement
public class JpaConfig {

    @Bean
    public OpenEntityManagerInViewFilter openEntityManagerInViewFilter() {
        return new OpenEntityManagerInViewFilter();  // Disable for REST APIs
    }
}

@Configuration
public class WebConfig implements WebMvcConfigurer {

    @Override
    public void configureMessageConverters(List<HttpMessageConverter<?>> converters) {
        // Jackson configured via application.yml, not here
    }
}
```

## Exception Handling

Single `@ControllerAdvice` for the entire API. Map exceptions to RFC 9457 ProblemDetail.

```java
@ControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(PatientNotFoundException.class)
    public ProblemDetail handleNotFound(PatientNotFoundException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, ex.getMessage());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ProblemDetail handleValidation(MethodArgumentNotValidException ex) {
        ProblemDetail pd = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, "Validation failed");
        pd.setProperty("errors", ex.getBindingResult().getFieldErrors().stream()
                .collect(Collectors.toMap(FieldError::getField, FieldError::getDefaultMessage)));
        return pd;
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ProblemDetail handleForbidden(AccessDeniedException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.FORBIDDEN, "Access denied");
    }
}
```

## Sequential ID Generators

Implement deterministic, sequential ID generators as utility classes.

```java
public final class PatientUidGenerator {

    private static final AtomicLong COUNTER = new AtomicLong(0);
    private static String LAST_DATE = "";

    public static synchronized String generate() {
        String today = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy"));
        if (!today.equals(LAST_DATE)) {
            LAST_DATE = today;
            COUNTER.set(0);
        }
        long next = COUNTER.incrementAndGet();
        return String.format("PHY-%s-%04d", today, next);
    }
}

public final class AppointmentIdGenerator {

    private static final AtomicLong COUNTER = new AtomicLong(0);
    private static String LAST_DATE = "";

    public static synchronized String generate() {
        String today = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyyMMdd"));
        if (!today.equals(LAST_DATE)) {
            LAST_DATE = today;
            COUNTER.set(0);
        }
        long next = COUNTER.incrementAndGet();
        return String.format("APT-%s-%03d", today, next);
    }
}
```

## Virtual Threads Configuration

Enable Virtual Threads in `application.yml`:

```yaml
spring:
  threads:
    virtual:
      enabled: true
```

**Caution**: Virtual threads pin on synchronized blocks, file I/O, native calls. Use `ReentrantLock` instead of `synchronized`, avoid blocking I/O in virtual threads.
