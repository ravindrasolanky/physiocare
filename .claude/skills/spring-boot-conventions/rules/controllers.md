# REST Controllers

## Controller Structure

Controllers are thin HTTP adapters. They accept requests, validate DTOs, delegate to services, and return responses.

```java
@RestController
@RequestMapping("/api/v1/patients")
@RequiredArgsConstructor
@Tag(name = "Patients", description = "Patient EMR management")
public class PatientController {

    private final PatientService patientService;

    @GetMapping
    @PreAuthorize("hasAuthority('PATIENT_READ')")
    @Operation(summary = "List patients with filtering and pagination")
    public ResponseEntity<Page<PatientListItemDTO>> list(
            @ParameterObject @Valid PatientFilterDTO filter,
            @ParameterObject Pageable pageable) {
        return ResponseEntity.ok(patientService.findAll(filter, pageable));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('PATIENT_READ')")
    @Operation(summary = "Get patient by ID")
    public ResponseEntity<PatientDTO> getById(@PathVariable Long id) {
        return ResponseEntity.ok(patientService.findById(id));
    }

    @GetMapping("/uid/{patientUid}")
    @PreAuthorize("hasAuthority('PATIENT_READ')")
    @Operation(summary = "Get patient by Patient UID (PHY-YYYY-NNNN)")
    public ResponseEntity<PatientDTO> getByUid(@PathVariable String patientUid) {
        return ResponseEntity.ok(patientService.findByPatientUid(patientUid));
    }

    @PostMapping
    @PreAuthorize("hasAuthority('PATIENT_CREATE')")
    @Operation(summary = "Create new patient")
    public ResponseEntity<PatientDTO> create(@Valid @RequestBody PatientCreateDTO dto) {
        return ResponseEntity.status(HttpStatus.CREATED).body(patientService.create(dto));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('PATIENT_UPDATE')")
    @Operation(summary = "Update patient")
    public ResponseEntity<PatientDTO> update(
            @PathVariable Long id,
            @Valid @RequestBody PatientUpdateDTO dto) {
        return ResponseEntity.ok(patientService.update(id, dto));
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasAuthority('PATIENT_UPDATE')")
    @Operation(summary = "Update patient status")
    public ResponseEntity<PatientDTO> updateStatus(
            @PathVariable Long id,
            @Valid @RequestBody PatientStatusUpdateDTO dto) {
        return ResponseEntity.ok(patientService.updateStatus(id, dto.status()));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('PATIENT_DELETE')")
    @Operation(summary = "Soft delete patient (mark inactive)")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        patientService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
```

## Request Parameter Standards

### Pagination & Sorting

Use Spring Data `Pageable` with `@ParameterObject`:

```java
@GetMapping
public ResponseEntity<Page<PatientListItemDTO>> list(
        @ParameterObject PatientFilterDTO filter,
        @ParameterObject Pageable pageable) {
    // Default: page=0, size=20, sort=createdAt,desc
}
```

Frontend sends: `?page=0&size=20&sort=createdAt,desc&sort=fullName,asc`

### Filtering

Use a dedicated filter DTO with `@ParameterObject`:

```java
public record PatientFilterDTO(
        String search,
        PatientStatus status,
        Long clinicId,
        LocalDate dateOfBirthFrom,
        LocalDate dateOfBirthTo,
        LocalDateTime createdAtFrom,
        LocalDateTime createdAtTo
) {}
```

Frontend sends: `?search=john&status=ACTIVE&clinicId=1&dateOfBirthFrom=1990-01-01`

### Path Variables

Use meaningful names, validate with `@PathVariable`:

```java
@GetMapping("/{id}")
public ResponseEntity<PatientDTO> getById(@PathVariable Long id) { ... }

@GetMapping("/uid/{patientUid}")
public ResponseEntity<PatientDTO> getByUid(@PathVariable String patientUid) { ... }
```

## Response Standards

### Success Responses

| Operation | Status | Body |
|-----------|--------|------|
| GET (single) | 200 | Entity DTO |
| GET (list) | 200 | `Page<T>` |
| POST (create) | 201 | Created Entity DTO |
| PUT/PATCH (update) | 200 | Updated Entity DTO |
| DELETE | 204 | Empty |

### Location Header for Creates

```java
@PostMapping
public ResponseEntity<PatientDTO> create(@Valid @RequestBody PatientCreateDTO dto) {
    PatientDTO created = patientService.create(dto);
    URI location = ServletUriComponentsBuilder.fromCurrentRequest()
            .path("/{id}")
            .buildAndExpand(created.id())
            .toUri();
    return ResponseEntity.created(location).body(created);
}
```

## OpenAPI Documentation

Use SpringDoc OpenAPI annotations:

```java
@RestController
@RequestMapping("/api/v1/appointments")
@RequiredArgsConstructor
@Tag(name = "Appointments", description = "Appointment scheduling and management")
@SecurityRequirement(name = "bearerAuth")
public class AppointmentController {

    private final AppointmentService appointmentService;

    @GetMapping
    @PreAuthorize("hasAuthority('APPOINTMENT_READ')")
    @Operation(
        summary = "List appointments",
        description = "Returns paginated appointments with filtering. Therapists see only their own appointments unless ADMIN."
    )
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Success",
            content = @Content(schema = @Schema(implementation = Page.class))),
        @ApiResponse(responseCode = "403", description = "Forbidden",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    })
    public ResponseEntity<Page<AppointmentListItemDTO>> list(
            @ParameterObject @Valid AppointmentFilterDTO filter,
            @ParameterObject Pageable pageable) {
        return ResponseEntity.ok(appointmentService.findAll(filter, pageable));
    }

    @PostMapping
    @PreAuthorize("hasAuthority('APPOINTMENT_CREATE')")
    @Operation(summary = "Schedule new appointment")
    @ApiResponses({
        @ApiResponse(responseCode = "201", description = "Created"),
        @ApiResponse(responseCode = "409", description = "Therapist conflict or daily limit exceeded",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class))),
        @ApiResponse(responseCode = "422", description = "Business rule violation",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    })
    public ResponseEntity<AppointmentDTO> create(@Valid @RequestBody AppointmentCreateDTO dto) {
        AppointmentDTO created = appointmentService.create(dto);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }
}
```

## Controller Testing with MockMvc

```java
@WebMvcTest(PatientController.class)
@Import({PatientService.class, PatientMapper.class, SecurityConfig.class})
@WithMockUser(authorities = "PATIENT_READ")
class PatientControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private PatientService patientService;

    @Test
    void list_returnsPagedPatients() throws Exception {
        PatientListItemDTO dto = new PatientListItemDTO(1L, "PHY-2024-0001", "John Doe", "M", 30, "9876543210", PatientStatus.ACTIVE, null);
        Page<PatientListItemDTO> page = new PageImpl<>(List.of(dto));

        when(patientService.findAll(any(), any())).thenReturn(page);

        mockMvc.perform(get("/api/v1/patients")
                        .param("page", "0")
                        .param("size", "20"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].patientUid").value("PHY-2024-0001"));
    }

    @Test
    void create_returnsCreated() throws Exception {
        PatientCreateDTO createDTO = new PatientCreateDTO("Jane Doe", LocalDate.of(1995, 5, 15), "F", "jane@test.com", "9876543211", null, null, null, 1L);
        PatientDTO responseDTO = new PatientDTO(2L, "PHY-2024-0002", "Jane Doe", LocalDate.of(1995, 5, 15), "F", "jane@test.com", "9876543211", null, null, null, PatientStatus.ACTIVE, 1L, null, null);

        when(patientService.create(any())).thenReturn(responseDTO);

        mockMvc.perform(post("/api/v1/patients")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(createDTO)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.patientUid").value("PHY-2024-0002"));
    }
}
```

## Versioning

Use URL versioning: `/api/v1/`, `/api/v2/`

```java
@RequestMapping("/api/v1/patients")  // Current version
```

## Content Negotiation

Default to JSON. Support `application/json` only for REST API.

```yaml
spring:
  mvc:
    contentnegotiation:
      favor-parameter: false
      media-types:
        json: application/json
```

## Request Validation

- Use `@Valid` on `@RequestBody` and `@ParameterObject` parameters
- Validation errors automatically return 400 with ProblemDetail (via GlobalExceptionHandler)
- Cross-field validation in service layer, not DTO

## Security Annotations

```java
@PreAuthorize("hasAuthority('PATIENT_READ')")           // Single permission
@PreAuthorize("hasAnyAuthority('ADMIN', 'THERAPIST')")  // Role-based
@PreAuthorize("hasAuthority('PATIENT_READ') and @patientSecurity.canAccess(#id)")  // Custom expression
```

Custom security expressions:

```java
@Component("patientSecurity")
public class PatientSecurity {

    public boolean canAccess(Long patientId) {
        // Check clinic membership, assignment, etc.
        return true;
    }
}
```

## Async Endpoints (When Needed)

For long-running operations, return `CompletableFuture` or use `DeferredResult`:

```java
@GetMapping("/report")
@PreAuthorize("hasAuthority('REPORT_GENERATE')")
public CompletableFuture<ResponseEntity<ReportDTO>> generateReport(@Valid ReportRequestDTO request) {
    return reportService.generateAsync(request)
            .thenApply(ResponseEntity::ok);
}
```

## Common Controller Patterns

### Bulk Operations

```java
@PostMapping("/bulk")
@PreAuthorize("hasAuthority('PATIENT_BULK_CREATE')")
public ResponseEntity<List<PatientDTO>> createBulk(@Valid @RequestBody List<PatientCreateDTO> dtos) {
    return ResponseEntity.status(HttpStatus.CREATED).body(patientService.createBulk(dtos));
}
```

### Export

```java
@GetMapping("/export")
@PreAuthorize("hasAuthority('PATIENT_EXPORT')")
public ResponseEntity<Resource> export(@ParameterObject PatientFilterDTO filter) {
    byte[] csv = patientService.exportCsv(filter);
    return ResponseEntity.ok()
            .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=patients.csv")
            .contentType(MediaType.parseMediaType("text/csv"))
            .body(new ByteArrayResource(csv));
}
```

### Import

```java
@PostMapping("/import")
@PreAuthorize("hasAuthority('PATIENT_IMPORT')")
public ResponseEntity<ImportResultDTO> importPatients(@RequestParam("file") MultipartFile file) {
    return ResponseEntity.ok(patientService.importFromCsv(file));
}
```

## Controller Anti-Patterns to Avoid

| Anti-Pattern | Correct Approach |
|--------------|------------------|
| Business logic in controller | Delegate to @Service |
| Manual DTO mapping in controller | Use MapStruct mapper |
| Transaction management in controller | @Transactional on service methods |
| Catching exceptions in controller | Let @ControllerAdvice handle |
| Returning entities directly | Return DTOs via mapper |
| Complex query building in controller | Use Specification in repository |
| Multiple service calls without transaction | Combine in single service method |
