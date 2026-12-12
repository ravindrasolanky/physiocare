# Spring Boot Testing - JUnit 5, Mockito, MockMvc, Testcontainers

## Overview

This skill defines testing conventions for the PhysioCare Spring Boot 4.x application using JUnit 5, Mockito, MockMvc, and Testcontainers for integration tests.

## Test Pyramid

```
         /\
        /  \     E2E Tests (Few) - Playwright/Cypress
       /----\    
      /      \   Integration Tests (Some) - @SpringBootTest + Testcontainers
     /--------\ 
    /          \ Unit Tests (Many) - @WebMvcTest, @DataJpaTest, plain JUnit
   /------------\
```

## Unit Tests

### Service Layer Tests

```java
@ExtendWith(MockitoExtension.class)
class PatientServiceTest {

    @Mock
    private PatientRepository patientRepository;

    @Mock
    private PatientMapper patientMapper;

    @Mock
    private AuditService auditService;

    @InjectMocks
    private PatientService patientService;

    @Test
    void create_generatesPatientUid_andSaves() {
        // Given
        PatientCreateDTO dto = new PatientCreateDTO(
                "John Doe", LocalDate.of(1990, 1, 15), "M",
                "john@test.com", "9876543210", null, null, null, 1L
        );
        Patient entity = new Patient();
        entity.setId(1L);
        Patient saved = new Patient();
        saved.setId(1L);
        saved.setPatientUid("PHY-2024-0001");
        PatientDTO expected = new PatientDTO(1L, "PHY-2024-0001", "John Doe", ...);

        when(patientMapper.toEntity(dto)).thenReturn(entity);
        when(patientRepository.save(entity)).thenReturn(saved);
        when(patientMapper.toDTO(saved)).thenReturn(expected);

        // When
        PatientDTO result = patientService.create(dto);

        // Then
        assertThat(result.patientUid()).startsWith("PHY-2024-");
        verify(patientRepository).save(entity);
        verify(auditService).log("PATIENT_CREATED", 1L);
    }

    @Test
    void create_duplicateEmail_throwsException() {
        // Given
        PatientCreateDTO dto = new PatientCreateDTO(
                "John Doe", LocalDate.of(1990, 1, 15), "M",
                "john@test.com", "9876543210", null, null, null, 1L
        );
        when(patientRepository.existsByEmailAndClinicId("john@test.com", 1L))
                .thenReturn(true);

        // When/Then
        assertThatThrownBy(() -> patientService.create(dto))
                .isInstanceOf(BusinessRuleViolationException.class)
                .hasFieldOrPropertyWithValue("ruleCode", "EMAIL_ALREADY_EXISTS");
    }
}
```

### Repository Tests (DataJpaTest)

```java
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Testcontainers
class PatientRepositoryTest {

    @Container
    static MySQLContainer<?> mysql = new MySQLContainer<>("mysql:8.0")
            .withDatabaseName("physiocare_test")
            .withUsername("test")
            .withPassword("test");

    @DynamicPropertySource
    static void configure(DataSourceProperties properties) {
        properties.setUrl(mysql.getJdbcUrl());
        properties.setUsername(mysql.getUsername());
        properties.setPassword(mysql.getPassword());
    }

    @Autowired
    private PatientRepository patientRepository;

    @Test
    void findByPatientUid_returnsPatient() {
        // Given
        Patient patient = Patient.builder()
                .patientUid("PHY-2024-0001")
                .fullName("John Doe")
                .clinicId(1L)
                .status(PatientStatus.ACTIVE)
                .build();
        patientRepository.saveAndFlush(patient);

        // When
        Optional<Patient> result = patientRepository.findByPatientUid("PHY-2024-0001");

        // Then
        assertThat(result).isPresent();
        assertThat(result.get().getFullName()).isEqualTo("John Doe");
    }

    @Test
    void findByStatusAndClinicId_returnsPagedResults() {
        // Given
        Patient p1 = Patient.builder().patientUid("PHY-2024-0001").fullName("A").clinicId(1L).status(PatientStatus.ACTIVE).build();
        Patient p2 = Patient.builder().patientUid("PHY-2024-0002").fullName("B").clinicId(1L).status(PatientStatus.INACTIVE).build();
        patientRepository.saveAllAndFlush(List.of(p1, p2));

        // When
        Page<Patient> result = patientRepository.findByStatusAndClinicId(
                PatientStatus.ACTIVE, 1L, PageRequest.of(0, 10)
        );

        // Then
        assertThat(result.getContent()).hasSize(1);
        assertThat(result.getContent().get(0).getPatientUid()).isEqualTo("PHY-2024-0001");
    }
}
```

## Controller Tests (WebMvcTest)

```java
@WebMvcTest(PatientController.class)
@Import({SecurityConfig.class, GlobalExceptionHandler.class})
class PatientControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private PatientService patientService;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    @WithMockUser(authorities = "PATIENT_READ")
    void list_returnsPagedPatients() throws Exception {
        // Given
        PatientListItemDTO dto = new PatientListItemDTO(
                1L, "PHY-2024-0001", "John Doe", "M", 34, "9876543210",
                PatientStatus.ACTIVE, LocalDateTime.now().minusDays(5)
        );
        Page<PatientListItemDTO> page = new PageImpl<>(List.of(dto));
        when(patientService.findAll(any(), any())).thenReturn(page);

        // When/Then
        mockMvc.perform(get("/api/v1/patients")
                        .param("page", "0")
                        .param("size", "20"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].patientUid").value("PHY-2024-0001"))
                .andExpect(jsonPath("$.content[0].fullName").value("John Doe"));
    }

    @Test
    @WithMockUser(authorities = "PATIENT_CREATE")
    void create_validRequest_returnsCreated() throws Exception {
        // Given
        PatientCreateDTO createDTO = new PatientCreateDTO(
                "Jane Doe", LocalDate.of(1995, 5, 15), "F",
                "jane@test.com", "9876543211", null, null, null, 1L
        );
        PatientDTO responseDTO = new PatientDTO(
                2L, "PHY-2024-0002", "Jane Doe", LocalDate.of(1995, 5, 15), "F",
                "jane@test.com", "9876543211", null, null, null,
                PatientStatus.ACTIVE, 1L, null, null
        );
        when(patientService.create(any())).thenReturn(responseDTO);

        // When/Then
        mockMvc.perform(post("/api/v1/patients")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(createDTO)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.patientUid").value("PHY-2024-0002"))
                .andExpect(header().exists("Location"));
    }

    @Test
    @WithMockUser(authorities = "PATIENT_CREATE")
    void create_invalidEmail_returnsBadRequest() throws Exception {
        // Given
        PatientCreateDTO createDTO = new PatientCreateDTO(
                "Jane Doe", LocalDate.of(1995, 5, 15), "F",
                "invalid-email", "9876543211", null, null, null, 1L
        );

        // When/Then
        mockMvc.perform(post("/api/v1/patients")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(createDTO)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.type").value("https://physiocare.com/problems/validation-error"))
                .andExpect(jsonPath("$.errors.email").exists());
    }

    @Test
    void list_unauthenticated_returnsUnauthorized() throws Exception {
        mockMvc.perform(get("/api/v1/patients"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(authorities = "WRONG_PERMISSION")
    void list_withoutPermission_returnsForbidden() throws Exception {
        mockMvc.perform(get("/api/v1/patients"))
                .andExpect(status().isForbidden());
    }
}
```

## Integration Tests (SpringBootTest + Testcontainers)

```java
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Testcontainers
@AutoConfigureMockMvc
@Transactional
class PatientIntegrationTest {

    @Container
    static MySQLContainer<?> mysql = new MySQLContainer<>("mysql:8.0")
            .withDatabaseName("physiocare_test")
            .withUsername("test")
            .withPassword("test");

    @DynamicPropertySource
    static void configure(DataSourceProperties properties) {
        properties.setUrl(mysql.getJdbcUrl());
        properties.setUsername(mysql.getUsername());
        properties.setPassword(mysql.getPassword());
    }

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private PatientRepository patientRepository;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    @WithMockUser(authorities = "PATIENT_CREATE")
    void fullCreateAndRead_flow() throws Exception {
        // Create
        PatientCreateDTO createDTO = new PatientCreateDTO(
                "Integration Test", LocalDate.of(1990, 1, 1), "M",
                "integration@test.com", "9876543210", null, null, null, 1L
        );

        MvcResult createResult = mockMvc.perform(post("/api/v1/patients")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(createDTO)))
                .andExpect(status().isCreated())
                .andReturn();

        PatientDTO created = objectMapper.readValue(
                createResult.getResponse().getContentAsString(), PatientDTO.class
        );

        // Read
        mockMvc.perform(get("/api/v1/patients/" + created.id()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.patientUid").value(created.patientUid()));
    }
}
```

## Test Data Builders

```java
public class PatientTestDataBuilder {

    private Long id = 1L;
    private String patientUid = "PHY-2024-0001";
    private String fullName = "John Doe";
    private LocalDate dateOfBirth = LocalDate.of(1990, 1, 15);
    private String gender = "M";
    private String email = "john@test.com";
    private String phone = "9876543210";
    private PatientStatus status = PatientStatus.ACTIVE;
    private Long clinicId = 1L;

    public PatientTestDataBuilder withId(Long id) { this.id = id; return this; }
    public PatientTestDataBuilder withPatientUid(String uid) { this.patientUid = uid; return this; }
    public PatientTestDataBuilder withFullName(String name) { this.fullName = name; return this; }
    public PatientTestDataBuilder withEmail(String email) { this.email = email; return this; }
    public PatientTestDataBuilder withStatus(PatientStatus status) { this.status = status; return this; }

    public Patient buildEntity() {
        return Patient.builder()
                .id(id)
                .patientUid(patientUid)
                .fullName(fullName)
                .dateOfBirth(dateOfBirth)
                .gender(gender)
                .email(email)
                .phone(phone)
                .status(status)
                .clinicId(clinicId)
                .build();
    }

    public PatientCreateDTO buildCreateDTO() {
        return new PatientCreateDTO(fullName, dateOfBirth, gender, email, phone, null, null, null, clinicId);
    }

    public PatientDTO buildDTO() {
        return new PatientDTO(id, patientUid, fullName, dateOfBirth, gender, email, phone,
                null, null, null, status, clinicId, LocalDateTime.now(), LocalDateTime.now());
    }
}

// Usage in tests
Patient patient = new PatientTestDataBuilder()
        .withFullName("Jane Smith")
        .withEmail("jane@test.com")
        .withStatus(PatientStatus.ACTIVE)
        .buildEntity();
```

## Test Utilities

```java
@Component
public class TestAuthUtil {

    public static MockHttpServletRequestBuilder withAuth(String... authorities) {
        return MockMvcRequestBuilders.get("/")
                .with(SecurityMockMvcRequestPostProcessors.user(
                        new CustomUserDetails(
                                1L, "testuser", "password", 1L,
                                Set.of(authorities), true
                        )
                ));
    }
}

// Usage
mockMvc.perform(withAuth("PATIENT_READ").get("/api/v1/patients"))
```

## Test Configuration

```java
@TestConfiguration
public class TestConfig {

    @Bean
    @Primary
    public JwtTokenProvider jwtTokenProvider() {
        return new JwtTokenProvider(new JwtProperties());
    }

    @Bean
    @Primary
    public PasswordEncoder passwordEncoder() {
        return NoOpPasswordEncoder.getInstance(); // For tests only
    }
}
```

## Testcontainers Setup

### Maven Dependencies

```xml
<dependency>
    <groupId>org.testcontainers</groupId>
    <artifactId>junit-jupiter</artifactId>
    <scope>test</scope>
</dependency>
<dependency>
    <groupId>org.testcontainers</groupId>
    <artifactId>mysql</artifactId>
    <scope>test</scope>
</dependency>
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-testcontainers</artifactId>
    <scope>test</scope>
</dependency>
```

### Application Properties for Tests

```yaml
# src/test/resources/application-test.yml
spring:
  datasource:
    url: jdbc:tc:mysql:8.0:///physiocare_test
    driver-class-name: org.testcontainers.jdbc.ContainerDatabaseDriver
  jpa:
    hibernate:
      ddl-auto: create-drop
    show-sql: true
  flyway:
    enabled: false

app:
  jwt:
    secret: test-secret-key-for-testing-only-min-32-chars
    access-token-expiry-ms: 3600000
```

## Running Tests

```bash
# Unit tests only
./mvnw test -Dtest=*UnitTest

# Integration tests only
./mvnw test -Dtest=*IntegrationTest

# All tests
./mvnw test

# With coverage
./mvnw test jacoco:report
```

## Test Naming Conventions

| Test Type | Naming Pattern | Example |
|-----------|----------------|---------|
| Unit | `*Test` | `PatientServiceTest` |
| Repository | `*RepositoryTest` | `PatientRepositoryTest` |
| Controller | `*ControllerTest` | `PatientControllerTest` |
| Integration | `*IntegrationTest` | `PatientIntegrationTest` |
| Test Class | `ClassNameTest` | `PatientServiceTest` |
| Test Method | `methodName_condition_expectedResult` | `create_duplicateEmail_throwsException` |

## Assertions

Use AssertJ for fluent assertions:

```java
assertThat(result).isNotNull();
assertThat(result.patientUid()).startsWith("PHY-2024-");
assertThat(result).usingRecursiveComparison()
        .ignoringFields("createdAt", "updatedAt")
        .isEqualTo(expected);

assertThatThrownBy(() -> service.create(dto))
        .isInstanceOf(BusinessRuleViolationException.class)
        .hasFieldOrPropertyWithValue("ruleCode", "EMAIL_ALREADY_EXISTS");
```

## Mocking Best Practices

- Use `@Mock` for dependencies, `@InjectMocks` for the class under test
- Prefer `MockitoExtension` over `@RunWith(MockitoJUnitRunner.class)`
- Use `ArgumentCaptor` for verifying complex arguments
- Reset mocks in `@BeforeEach` if shared across tests
- Don't over-mock - test real behavior where possible

## Common Pitfalls

| Pitfall | Solution |
|---------|----------|
| `@DataJpaTest` uses H2 by default | Use `@AutoConfigureTestDatabase(replace = NONE)` + Testcontainers |
| Tests slow due to context reload | Use `@DirtiesContext` sparingly, prefer `@Transactional` rollback |
| Flaky tests from shared state | Each test creates own data, use `@Transactional` |
| Missing security context in tests | Use `@WithMockUser` or `SecurityMockMvcRequestPostProcessors` |
| Port conflicts in integration tests | Use `RANDOM_PORT` |
