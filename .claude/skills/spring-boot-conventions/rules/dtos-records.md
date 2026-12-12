# DTOs & Records

## Java Records for DTOs

Use Java `record` for all request/response DTOs. Records are immutable, concise, and provide built-in `equals()`, `hashCode()`, `toString()`.

```java
public record PatientCreateDTO(
    @NotBlank @Size(max = 100) String fullName,
    @NotNull LocalDate dateOfBirth,
    @NotBlank @Pattern(regexp = "^[MF]$") String gender,
    @NotBlank @Email String email,
    @NotBlank @Pattern(regexp = "^\\+?[1-9]\\d{1,14}$") String phone,
    String emergencyContactName,
    String emergencyContactPhone,
    AddressDTO address,
    @NotNull Long clinicId
) {}

public record PatientDTO(
    Long id,
    String patientUid,
    String fullName,
    LocalDate dateOfBirth,
    String gender,
    String email,
    String phone,
    String emergencyContactName,
    String emergencyContactPhone,
    AddressDTO address,
    PatientStatus status,
    Long clinicId,
    LocalDateTime createdAt,
    LocalDateTime updatedAt
) {}
```

## Nested DTOs as Records

```java
public record AddressDTO(
    String line1,
    String line2,
    String city,
    String state,
    @Pattern(regexp = "^\\d{6}$") String pincode,
    String country,
    String landmark,
    Double latitude,
    Double longitude
) {}
```

## List/Page Response DTOs

```java
public record PatientListItemDTO(
    Long id,
    String patientUid,
    String fullName,
    String gender,
    Integer age,
    String phone,
    PatientStatus status,
    LocalDateTime lastVisitAt
) {}

public record PageResponse<T>(
    List<T> content,
    int pageNumber,
    int pageSize,
    long totalElements,
    int totalPages,
    boolean first,
    boolean last
) {}
```

## Filter/Query DTOs

```java
public record PatientFilterDTO(
    String search,
    PatientStatus status,
    Long clinicId,
    LocalDate dateOfBirthFrom,
    LocalDate dateOfBirthTo,
    LocalDateTime createdAtFrom,
    LocalDateTime createdAtTo
) {
    public static PatientSpecification from(PatientFilterDTO filter) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (filter.search() != null) {
                predicates.add(cb.or(
                    cb.like(cb.lower(root.get("fullName")), "%" + filter.search().toLowerCase() + "%"),
                    cb.like(cb.lower(root.get("patientUid")), "%" + filter.search().toLowerCase() + "%"),
                    cb.like(cb.lower(root.get("phone")), "%" + filter.search() + "%")
                ));
            }
            if (filter.status() != null) {
                predicates.add(cb.equal(root.get("status"), filter.status()));
            }
            if (filter.clinicId() != null) {
                predicates.add(cb.equal(root.get("clinicId"), filter.clinicId()));
            }
            // ... date range predicates
            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }
}
```

## Update DTOs (Partial Updates)

```java
public record PatientUpdateDTO(
    @Size(max = 100) String fullName,
    LocalDate dateOfBirth,
    @Pattern(regexp = "^[MF]$") String gender,
    @Email String email,
    @Pattern(regexp = "^\\+?[1-9]\\d{1,14}$") String phone,
    String emergencyContactName,
    String emergencyContactPhone,
    AddressDTO address,
    PatientStatus status
) {}
```

## Enum DTOs

```java
public enum PatientStatus {
    ACTIVE, INACTIVE, DISCHARGED, DECEASED
}

public enum AppointmentStatus {
    SCHEDULED, CHECKED_IN, IN_PROGRESS, COMPLETED, CANCELLED, NO_SHOW
}

public enum BillingMode {
    PER_SESSION, PACKAGE_DEDUCTION
}

public enum PaymentMethod {
    CASH, CARD, UPI, INSURANCE, BANK_TRANSFER, CHEQUE
}
```

## Jackson Configuration

Configure Jackson in `application.yml` for consistent serialization:

```yaml
spring:
  jackson:
    serialization:
      WRITE_DATES_AS_TIMESTAMPS: false
      WRITE_DURATIONS_AS_TIMESTAMPS: false
    deserialization:
      ADJUST_DATES_TO_CONTEXT_TIME_ZONE: false
    mapper:
      ACCEPT_CASE_INSENSITIVE_ENUMS: true
    default-property-inclusion: non_null
```

## MapStruct for Entity ↔ DTO

```java
@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.IGNORE)
public interface PatientMapper {

    PatientDTO toDTO(Patient entity);
    PatientListItemDTO toListItemDTO(Patient entity);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "patientUid", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    @Mapping(target = "version", ignore = true)
    Patient toEntity(PatientCreateDTO dto);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "patientUid", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    @Mapping(target = "version", ignore = true)
    void updateEntity(PatientUpdateDTO dto, @MappingTarget Patient entity);
}
```

## Validation Groups

```java
public interface OnCreate {}
public interface OnUpdate {}

public record PatientCreateDTO(
    @NotBlank(groups = OnCreate.class) @Size(max = 100) String fullName,
    @NotNull(groups = OnCreate.class) LocalDate dateOfBirth,
    // ...
) {}

@Validated
@RestController
public class PatientController {

    @PostMapping
    public ResponseEntity<PatientDTO> create(@Validated(OnCreate.class) @RequestBody PatientCreateDTO dto) {
        // ...
    }

    @PutMapping("/{id}")
    public ResponseEntity<PatientDTO> update(@PathVariable Long id, @Validated(OnUpdate.class) @RequestBody PatientUpdateDTO dto) {
        // ...
    }
}
```

## API Response Envelope (Optional)

For consistent API responses, use a generic envelope:

```java
public record ApiResponse<T>(
    boolean success,
    T data,
    String message,
    Instant timestamp
) {
    public static <T> ApiResponse<T> ok(T data) {
        return new ApiResponse<>(true, data, null, Instant.now());
    }

    public static <T> ApiResponse<T> ok(T data, String message) {
        return new ApiResponse<>(true, data, message, Instant.now());
    }
}
```

**Note**: Spring Boot 3.2+ returns `ProblemDetail` for errors automatically via `@ControllerAdvice`. Use `ApiResponse` only for successful responses if envelope pattern is required by frontend contract.
