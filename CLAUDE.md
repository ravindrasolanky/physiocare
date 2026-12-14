# PhysioCare - Project Implementation CLAUDE.md

## Project Overview

This project implements the **PhysioCare** Physiotherapy & Rehabilitation Center Management Platform as a **decoupled Spring Boot 4.x (Java 21+) REST API with React 19 + TypeScript frontend**, replacing the existing Laravel 13.x implementation.

### Source & Target Stacks

| Layer | Source (Laravel) | Target (Spring Boot + React) |
|-------|------------------|------------------------------|
| Backend Framework | Laravel 13.x (PHP 8.3) | Spring Boot 4.x (Java 21+) |
| Security / Auth | Laravel Auth Session / Sanctum | Spring Security 7 + JWT Tokens (stateless) |
| Persistence | Eloquent ORM | Spring Data JPA / Hibernate |
| Database | MySQL 8.0 | PostgreSQL 16 / MySQL 8.0 |
| Concurrency Control | `lockForUpdate()` | `@Lock(LockModeType.PESSIMISTIC_WRITE)` |
| Frontend Framework | Blade + Alpine.js | React 19 + TypeScript strict mode, function components only |
| Styling | Tailwind CSS v4 | Tailwind CSS v4 |
| Build Tool | Vite + Laravel Plugin | Vite + React Plugin (SWC) |
| JSON Serialization | Laravel JSON Resources | Jackson 3 |
| API Format | Server-rendered Blade / REST | Pure JSON REST API |

---

## Key Reference Paths

### Environment Notes
- **Environment Commands & Config**: `docs/ENVIRONMENT_NOTES.md` - Working commands, credentials, API endpoints, JWT details, and test payloads for Windows PowerShell

### Specification Documents (11 files)
- **Primary**: `spec/` (source of truth)
  - `spec/00_overview_and_architecture.md` - System architecture, tech stack, identifiers, security
  - `spec/01_user_roles_and_permissions.md` - RBAC matrix (5 roles × 30+ resources), JWT claims, Spring Security annotations
  - `spec/02_database_schema.md` - 15 table schemas, FK rules, JSON columns, JPA mappings, concurrency
  - `spec/03_global_settings.md` - Application config, business rules, feature flags, ConfigurationProperties
  - `spec/04_authentication.md` - JWT auth flow, login/register, token refresh, password reset
  - `spec/05_patient_emr.md` - Patient EMR, UID generation (PHY-YYYY-NNNN), medical history, address geocoding
  - `spec/06_appointments_scheduling.md` - Clinic/home visits, token queue, travel fees, therapist buffers
  - `spec/07_treatment_sessions.md` - VAS pain tracking, modalities, dual billing (package vs per-session)
  - `spec/08_billing_invoicing.md` - Dual billing engine, invoices (INV-YYYYMMDD-NNN), payments, packages
  - `spec/09_exercise_library.md` - Exercise catalog, body regions, prescription generator
  - `spec/10_dashboard_analytics.md` - Role-specific dashboards, KPIs, workload analytics
  - `spec/11_equipment_tracking.md` - Equipment inventory, maintenance, assignment

- **Copied**: `docs/specs/` (mirror for reference)

### Legacy Application Screens (for UI/UX reference)
- **Screenshots**: `docs/legacy-screens/` - Desktop (1280x720) + Mobile (375x667) for each page/role
- **Exploration Data**: `docs/legacy-screens/exploration-results.json` - Complete Playwright capture data
- **Screen Inventory**: `docs/legacy-screens/screen-inventory.md` - Documented pages with URLs, forms, fields, actions, tables, navigation

### Existing Laravel Source (for domain logic reference only)
- `php-code/` - Laravel 13.x implementation (models, controllers, views, routes, tests)
- **Do NOT modify** - Read-only for understanding business logic

---

## Core Domain Concepts

### Identifier Formats (Auto-Generated)

| Entity | Format | Example |
|--------|--------|---------|
| Patient UID | `PHY-{YYYY}-{0000}` | `PHY-2026-0001` |
| Appointment Code | `APT-{YYYYMMDD}-{000d}` | `APT-20261210-003` |
| Invoice Number | `INV-{YYYYMMDD}-{000d}` | `INV-20261210-014` |
| Payment Receipt | `PAY-{YYYYMMDD}-{000d}` | `PAY-20261210-009` |
| Daily Token No. | Integer (1, 2, 3...) | `12` |

### User Roles (5 Roles)
1. **Admin** - Full system access, financials, configuration
2. **Therapist** - Clinical schedules, treatment sessions, exercise prescription, zero financial visibility
3. **Receptionist** - Daily desk, queue management, invoice issuance, payments, patient registration
4. **Patient** - Portal access (future phase)
5. **Auditor** - Read-only compliance access (future phase)

### Dual Billing Engine
- **Pay-Per-Session**: Base service rate + home travel charges (distance × rate) + consumables
- **Prepaid Packages**: 10/20-session bundles with atomic punch-card deduction using **pessimistic locking**

### Key Clinical Features
- **VAS Pain Scale** (0-10) per encounter
- **Clinical Modalities**: IFT, TENS, Ultrasound, Dry Needling, Traction, Manual Therapy, etc.
- **Home Visits**: GPS coordinates, landmarks, travel distance, buffer time, custom surcharges
- **Exercise Prescription**: Body regions, sets/reps/hold/frequency, PDF generation

---

## Implementation Phases

### Phase 1: Foundation & Authentication (CURRENT)
**Goal**: Basic app with login/authentication, JWT tokens, role-based access

#### 1.1 Project Setup
- [ ] Initialize Spring Boot 4.x project (Java 21, Maven/Gradle)
- [ ] Configure PostgreSQL/MySQL datasource
- [ ] Set up Spring Security 7 with JWT (stateless)
- [ ] Configure Jackson 3 for JSON serialization
- [ ] Set up Flyway/Liquibase for migrations
- [ ] Configure OpenAPI 3.1 documentation
- [ ] Set up Testcontainers for integration tests

#### 1.2 Database Schema (Core Tables)
- [ ] `users` table with role column (enum: ADMIN, THERAPIST, RECEPTIONIST, PATIENT, AUDITOR)
- [ ] `patients` table with UID generation (PHY-YYYY-NNNN)
- [ ] `roles` and `permissions` tables (if using separate RBAC tables per spec)
- [ ] `system_settings` table for global configuration

#### 1.3 Authentication API
- [ ] POST `/api/auth/login` - JWT token generation
- [ ] POST `/api/auth/refresh` - Token refresh
- [ ] POST `/api/auth/logout` - Token blacklist (if needed)
- [ ] GET `/api/auth/me` - Current user profile with role/permissions
- [ ] Password reset flow (email + token)

#### 1.4 React Frontend Setup
- [ ] Initialize React 19 + TypeScript + Vite (SWC)
- [ ] Configure Tailwind CSS v4
- [ ] Set up Axios/TanStack Query for API calls
- [ ] Implement JWT interceptor (Authorization header)
- [ ] Create login page with role-based redirect
- [ ] Implement route guards (RBAC)

#### 1.5 Unit & Integration Tests
- [ ] Auth controller tests (login, refresh, logout, me)
- [ ] JWT token generation/validation tests
- [ ] Role-based access control tests
- [ ] Frontend component tests (login form, protected routes)

---

### Phase 2: Patient EMR (Electronic Medical Records)
**Goal**: Complete patient management with UID generation, medical history, address geocoding

#### 2.1 Backend - Patient Module
- [ ] `Patient` JPA entity with all fields from spec/05_patient_emr.md
- [ ] `PatientRepository` with custom queries
- [ ] `PatientService` with UID generation logic (sequential per year)
- [ ] `PatientController` REST endpoints:
  - GET `/api/patients` - Paginated, searchable, filterable list
  - POST `/api/patients` - Create patient (auto-generate UID)
  - GET `/api/patients/{id}` - Full EMR view
  - PUT `/api/patients/{id}` - Update patient
  - DELETE `/api/patients/{id}` - Soft delete
- [ ] Address geocoding integration (lat/lng from address)

#### 2.2 Frontend - Patient Module
- [ ] Patient directory page with search/filter (desktop + mobile)
- [ ] Patient create/edit form (multi-step if needed)
- [ ] Patient detail/view page (EMR dashboard)
- [ ] Active packages with visual punch cards
- [ ] Treatment session history
- [ ] Billing history

#### 2.3 Tests
- [ ] Patient UID generation tests (concurrency, year rollover)
- [ ] CRUD API tests with various roles
- [ ] Search/filter/pagination tests
- [ ] Frontend component tests

---

### Phase 3: Appointments & Scheduling
**Goal**: Clinic visits + home visits with token queue, travel fees, therapist buffers

#### 3.1 Backend
- [ ] `Appointment` entity (clinic vs home visit, token_number, travel fields)
- [ ] `AppointmentService` with:
  - Daily token sequence generation
  - Travel fee calculation (distance × rate + surcharge)
  - Therapist schedule buffer management
  - Conflict detection
- [ ] `AppointmentController` endpoints

#### 3.2 Frontend
- [ ] Appointment calendar/list view with filters (date, location, therapist)
- [ ] Schedule appointment form (clinic/home toggle)
- [ ] Home visit travel details calculator
- [ ] Status management (scheduled, in-progress, completed, cancelled)

#### 3.3 Tests
- [ ] Token sequence concurrency tests
- [ ] Travel fee calculation tests
- [ ] Schedule conflict tests

---

### Phase 4: Treatment Sessions & Clinical EMR
**Goal**: Session recording with VAS, modalities, dual billing mode

#### 4.1 Backend
- [ ] `TreatmentSession` entity with VAS, modalities (JSON), clinical notes
- [ ] `TreatmentSessionService` with:
  - Dual billing logic (package deduction vs per-session invoice)
  - **Pessimistic locking** for package session deduction (`@Lock(PESSIMISTIC_WRITE)`)
  - Modality validation
- [ ] `TreatmentSessionController` endpoints

#### 4.2 Frontend
- [ ] Session recording form (VAS slider, modality checkboxes, billing mode toggle)
- [ ] Session list with VAS badges, billing indicators
- [ ] Session detail view

#### 4.3 Tests
- [ ] Package deduction concurrency tests (critical)
- [ ] Per-session invoice calculation tests
- [ ] VAS/modalities validation tests

---

### Phase 5: Billing & Invoicing Engine
**Goal**: Complete dual billing - per-session invoices, package invoices, payments, receipts

#### 5.1 Backend
- [ ] `Invoice` entity (per-session vs package, INV-YYYYMMDD-NNN)
- [ ] `Payment` entity (PAY-YYYYMMDD-NNN, multiple methods)
- [ ] `Package` entity (10/20 sessions, pricing)
- [ ] `PatientPackage` entity (punch card tracking, sessions_remaining)
- [ ] `BillingService` with:
  - Per-session invoice calculation (base + travel + consumables)
  - Package invoice creation
  - Payment allocation (oldest invoice first)
  - Balance tracking
- [ ] `BillingController` endpoints

#### 5.2 Frontend
- [ ] Billing desk with KPI cards
- [ ] Invoice list with filters (type, status, date)
- [ ] Printable invoice/receipt
- [ ] Payment recording form
- [ ] Package sale form

#### 5.3 Tests
- [ ] Invoice number generation tests
- [ ] Payment allocation tests
- [ ] Package session deduction + payment tests
- [ ] Balance calculation tests

---

### Phase 6: Exercise Library & Prescription
**Goal**: Exercise catalog with body regions, prescription generator

#### 6.1 Backend
- [ ] `Exercise` entity (body_region, category, instructions, media_url)
- [ ] `Prescription` entity (patient, exercise, sets, reps, hold, frequency, duration)
- [ ] Exercise filtering by body region/category
- [ ] Prescription PDF generation

#### 6.2 Frontend
- [ ] Exercise library with filters
- [ ] Prescribe-to-patient modal/form
- [ ] Patient exercise plan view

#### 6.3 Tests
- [ ] Exercise CRUD tests
- [ ] Prescription generation tests

---

### Phase 7: Dashboards & Analytics
**Goal**: Role-specific dashboards per spec/10_dashboard_analytics.md

#### 7.1 Backend
- [ ] Dashboard aggregation queries per role
- [ ] Admin: Financial KPIs, therapist workload, package utilization
- [ ] Therapist: Today's schedule, session progress, home visit queue
- [ ] Receptionist: Daily collections, queue, unpaid balances

#### 7.2 Frontend
- [ ] Role-aware dashboard layouts
- [ ] Stat cards, charts (using Recharts/Chart.js)
- [ ] Quick action buttons

#### 7.3 Tests
- [ ] Dashboard data accuracy tests
- [ ] Role-based data visibility tests

---

### Phase 8: Equipment Tracking
**Goal**: Equipment inventory, maintenance, assignment

---

## Development Standards

### Backend (Spring Boot)
- **Language**: Java 21+ (records for DTOs, sealed types for enums, text blocks for SQL)
- **Architecture**: Layered (Controller → Service → Repository) or CQRS (per spec)
- **DI**: Constructor injection only (no Lombok, no field injection)
- **Validation**: Jakarta Bean Validation on DTOs
- **Errors**: RFC 9457 Problem Details (Spring Boot 3+ built-in)
- **Database**: Flyway migrations (V1__init.sql, V2__...)
- **Testing**: JUnit 5, Mockito, MockMvc, Testcontainers
- **Concurrency**: `@Lock(LockModeType.PESSIMISTIC_WRITE)` for package deduction
- **DTOs**: Jackson 3 with `@JsonView` for field-level masking per role

### Spring Boot 4.x Testing Conventions (Critical - Use These Imports)

#### Controller Tests (@WebMvcTest)
```java
// CORRECT imports for Spring Boot 4.x
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;  // NOT spring-boot-test-autoconfigure
import org.springframework.test.context.bean.override.mockito.MockitoBean;  // NOT @MockBean
import org.springframework.beans.factory.annotation.Autowired;  // Standard
import org.springframework.test.web.servlet.MockMvc;  // Standard
import com.fasterxml.jackson.databind.ObjectMapper;  // Jackson 3

@WebMvcTest(controllers = AuthController.class)
@Import({SecurityConfig.class, GlobalExceptionHandler.class, JacksonConfig.class})
@ActiveProfiles("test")
class AuthControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AuthService authService;

    @MockitoBean
    private RefreshTokenService refreshTokenService;

    @MockitoBean
    private CustomUserDetailsService userDetailsService;

    @Autowired
    private ObjectMapper objectMapper;

    // Use plain Mockito.mock() for entities (User, RefreshToken, etc.)
    // NOT @MockBean or @MockitoBean on entity classes
    User user = Mockito.mock(User.class);
}
```

#### Service/Unit Tests
```java
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.Mock;
import org.mockito.InjectMocks;

@ExtendWith(MockitoExtension.class)
class PatientServiceTest {

    @Mock
    private PatientRepository patientRepository;

    @Mock
    private PatientMapper patientMapper;

    @InjectMocks
    private PatientService patientService;

    @Test
    void create_generatesPatientUid_andSaves() { ... }
}
```

#### Repository Tests (@DataJpaTest)
```java
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.containers.MySQLContainer;
import org.springframework.test.context.DynamicPropertySource;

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
}
```

#### Integration Tests (@SpringBootTest)
```java
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Testcontainers
@AutoConfigureMockMvc
@ActiveProfiles("test")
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
}
```

#### Key Import Differences (Spring Boot 3.x → 4.x)

| Old Import (Boot 3) | New Import (Boot 4) |
|---------------------|---------------------|
| `org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest` | `org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest` |
| `org.springframework.boot.test.mock.mockito.MockBean` | `org.springframework.test.context.bean.override.mockito.MockitoBean` |
| `org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc` | **Removed** - use `@AutoConfigureMockMvc` from `spring-boot-test` |
| `org.springframework.test.context.ActiveProfiles` | Same |

#### Required Test Dependencies (pom.xml)
```xml
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-test</artifactId>
    <scope>test</scope>
</dependency>
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-test-autoconfigure</artifactId>
    <scope>test</scope>
</dependency>
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-webmvc-test</artifactId>
    <scope>test</scope>
</dependency>
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-security-test</artifactId>
    <scope>test</scope>
</dependency>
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

#### Test Annotations Summary
| Test Type | Annotation | Key Imports |
|-----------|------------|-------------|
| Controller (slice) | `@WebMvcTest` | `org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest` |
| Repository (slice) | `@DataJpaTest` | `org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest` |
| Service (unit) | `@ExtendWith(MockitoExtension.class)` | `org.mockito.junit.jupiter.MockitoExtension` |
| Integration | `@SpringBootTest` + `@Testcontainers` | `org.springframework.boot.test.context.SpringBootTest` |
| Mock beans | `@MockitoBean` | `org.springframework.test.context.bean.override.mockito.MockitoBean` |
| Mock entities | `Mockito.mock(Entity.class)` | `org.mockito.Mockito.mock` |

### Frontend (React 19 + TypeScript)
- **Components**: Function components only, strict TypeScript
- **State**: TanStack Query (server), Zustand/Context (client)
- **Forms**: React Hook Form + Zod validation
- **Routing**: React Router v7 with route guards
- **Styling**: Tailwind CSS v4 (utility-first, design tokens)
- **Design System**: 
  - Brand: `#62845E` (sage green), `#FAF7F2` (ivory)
  - Font: Plus Jakarta Sans
  - Spacing: 4px base unit
- **Testing**: Vitest + React Testing Library

### Code Quality
- **Format**: Prettier + ESLint (frontend), Spotless/Google Java Format (backend)
- **Git**: Conventional commits, feature branches
- **CI**: GitHub Actions / Maven verify

### API Documentation (OpenAPI 3.1 / Swagger)

**Configuration**: SpringDoc OpenAPI 2.8.0 configured in `OpenApiConfig.java`

**Access Points**:
- Swagger UI: `http://localhost:8089/swagger-ui.html`
- OpenAPI JSON: `http://localhost:8089/v3/api-docs`
- OpenAPI YAML: `http://localhost:8089/v3/api-docs.yaml`

**Standards for New Endpoints**:
1. **Class-level**: `@Tag(name = "ResourceName", description = "Description")` on every controller
2. **Method-level**: `@Operation(summary = "...", description = "...")` on every endpoint
3. **Parameters**: `@Parameter(description = "...")` for path/query params
4. **Responses**: `@ApiResponses` with `@ApiResponse` for each expected status code
5. **Request Body**: `@io.swagger.v3.oas.annotations.parameters.RequestBody` with `@Content` and `@Schema`
6. **Security**: Endpoints secured with `@PreAuthorize` automatically appear as secured in Swagger
7. **DTOs**: Use `@Schema(description = "...")` on record fields for field-level documentation

**Example Controller Template**:
```java
@RestController
@RequestMapping("/api/v1/resource")
@Tag(name = "Resource", description = "Resource management")
public class ResourceController {
    
    @GetMapping
    @PreAuthorize("hasAuthority('RESOURCE_READ')")
    @Operation(summary = "List resources", description = "Paginated, searchable list")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Paged list",
                content = @Content(schema = @Schema(implementation = ResourceListDTO.class))),
        @ApiResponse(responseCode = "401", description = "Unauthorized"),
        @ApiResponse(responseCode = "403", description = "Forbidden")
    })
    public ResponseEntity<Page<ResourceListDTO>> list(ResourceFilterDTO filter, Pageable pageable) {
        return ResponseEntity.ok(service.findAll(filter, pageable));
    }
}
```

**Authentication in Swagger UI**:
1. Click "Authorize" button (top right)
2. Enter: `Bearer <accessToken>` (get token from POST `/api/v1/auth/login`)
3. All secured endpoints will now include the Authorization header

---

## Testing Requirements

### Every Feature Must Have:
1. **Unit Tests** - Pure logic (services, utilities, calculations)
   - Package deduction concurrency
   - UID generation
   - Fee calculations
   - VAS/modalities validation

2. **Integration Tests** - API endpoints with Testcontainers
   - Full request/response cycles
   - Auth + RBAC scenarios
   - Database transactions

3. **Frontend Tests** - Component behavior
   - Form validation
   - API integration (MSW mocking)
   - Role-based rendering

4. **E2E Tests** (Phase 2+) - Critical user flows
   - Login → Patient create → Appointment → Session → Billing
   - Package purchase → Session deduction → Exhaustion

### Test Coverage Targets
- Backend: ≥ 85% line coverage (critical paths 100%)
- Frontend: ≥ 80% component coverage
- All tests must pass in CI before merge

---

## Running the Application

### Prerequisites
- Java 21+ (Temurin/Eclipse)
- Node.js 20+ (LTS)
- PostgreSQL 16 / MySQL 8.0
- Docker (for Testcontainers)

### Backend
```bash
cd app/backend
mvn spring-boot:run
# or
mvn verify  # runs tests + build
```

### Frontend
```bash
cd app/frontend
npm install
npm run dev      # development
npm run build    # production build
npm run test     # vitest
```

### Database
- Flyway runs automatically on startup
- Testcontainers spins up ephemeral DB for tests

---

## Key Spec References for Implementation

| Feature | Spec File | Key Sections |
|---------|-----------|--------------|
| Architecture | 00_overview_and_architecture.md | Stack mapping, identifiers, security |
| RBAC | 01_user_roles_and_permissions.md | Role matrix, JWT claims, @PreAuthorize |
| Database | 02_database_schema.md | 15 tables, FK, JSON, JPA mappings |
| Config | 03_global_settings.md | application.yml, system_settings, flags |
| Auth | 04_authentication.md | JWT flow, login, refresh, reset |
| Patient EMR | 05_patient_emr.md | UID gen, medical history, geocoding |
| Appointments | 06_appointments_scheduling.md | Tokens, home visits, travel, buffers |
| Sessions | 07_treatment_sessions.md | VAS, modalities, dual billing, locking |
| Billing | 08_billing_invoicing.md | Dual engine, invoices, payments, packages |
| Exercises | 09_exercise_library.md | Catalog, prescription, PDF |
| Dashboards | 10_dashboard_analytics.md | Role-specific KPIs, queries |
| Equipment | 11_equipment_tracking.md | Inventory, maintenance |

---

## Legacy UI Reference (for UX parity)

The `docs/legacy-screens/` contains:
- **Screenshots**: Every page at desktop (1280×720) and mobile (375×667) for each role
- **exploration-results.json**: Raw Playwright data with forms, fields, buttons, tables, navigation
- **screen-inventory.md**: Human-readable documentation of each page

Use these to ensure the React frontend matches or improves upon the Laravel UX:
- Navigation structure (sidebar + top bar)
- Form layouts and field groupings
- Table columns and actions
- Role-specific menu visibility
- Responsive breakpoints

---

## Current Status: Phase 1 - Foundation & Authentication ✅ COMPLETE

**Completed**:
- [x] Spring Boot 4.x project with Java 21, Maven
- [x] PostgreSQL/MySQL datasource configuration
- [x] Spring Security 7 with stateless JWT authentication
- [x] Jackson 3 for JSON serialization
- [x] Flyway migration (V1__init.sql) with users, roles, permissions, refresh_tokens tables
- [x] JWT token generation/validation (access: 15min, refresh: 7 days)
- [x] Auth endpoints: POST `/api/v1/auth/login`, POST `/api/v1/auth/refresh`, POST `/api/v1/auth/logout`, GET `/api/v1/auth/me`
- [x] Global exception handler with RFC 9457 Problem Details
- [x] Role-based method security with `@PreAuthorize` (hasAuthority)
- [x] React 18 + TypeScript + Vite (SWC) frontend
- [x] Tailwind CSS v3 with custom design tokens (Sage Green #62845E)
- [x] TanStack Query for server state management
- [x] Zustand for client state (auth persistence with localStorage)
- [x] Axios interceptor with automatic token refresh on 401
- [x] React Router v6 with ProtectedRoute component (RBAC guards)
- [x] Login page with React Hook Form + Zod validation
- [x] Dashboard with stats cards and role-filtered quick actions
- [x] Layout with Sidebar + Header (permission-filtered navigation)
- [x] Placeholder pages: Patients, Appointments, Billing, Settings
- [x] Backend unit tests: 6/6 AuthControllerTest passing
- [x] Frontend production build successful
- [x] Backend compiles and runs

**Verified Working**:
- Backend: `./mvnw spring-boot:run` → starts on port 8080
- Frontend: `npm run dev` → starts on port 5173 (proxies to 8080)
- Login flow: admin/admin123 → JWT tokens → dashboard
- Role-based navigation visible per user permissions
- Token auto-refresh works transparently

---

## Next Phase: Phase 2 - Patient EMR (Electronic Medical Records)

**Goal**: Complete patient management with UID generation (PHY-YYYY-NNNN), medical history, address geocoding

### 2.1 Backend - Patient Module
- [ ] `Patient` JPA entity with all fields from spec/05_patient_emr.md
- [ ] `PatientRepository` with custom queries (search, filter, pagination)
- [ ] `PatientService` with UID generation logic (sequential per year, concurrency-safe)
- [ ] `PatientController` REST endpoints:
  - GET `/api/v1/patients` - Paginated, searchable, filterable list
  - POST `/api/v1/patients` - Create patient (auto-generate UID)
  - GET `/api/v1/patients/{id}` - Full EMR view
  - PUT `/api/v1/patients/{id}` - Update patient
  - DELETE `/api/v1/patients/{id}` - Soft delete
- [ ] Address geocoding integration (lat/lng from address)
- [ ] Unit tests for UID generation (concurrency, year rollover)
- [ ] Controller tests with various roles (PATIENT_READ, PATIENT_CREATE, etc.)
- [ ] Integration tests with Testcontainers

### 2.2 Frontend - Patient Module
- [ ] Patient directory page with search/filter (desktop + mobile)
- [ ] Patient create/edit form (multi-step if needed, React Hook Form + Zod)
- [ ] Patient detail/view page (EMR dashboard with tabs: Overview, Sessions, Billing, Packages)
- [ ] Active packages with visual punch cards
- [ ] Treatment session history
- [ ] Billing history
- [ ] Connect to backend API via TanStack Query

### 2.3 Tests
- [ ] Patient UID generation tests (concurrency, year rollover)
- [ ] CRUD API tests with various roles
- [ ] Search/filter/pagination tests
- [ ] Frontend component tests (form validation, API integration with MSW)

---

All implementation must be **fully unit tested, buildable, and runnable** at each step.