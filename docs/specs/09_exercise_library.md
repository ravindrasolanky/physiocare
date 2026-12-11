# PhysioCare - Exercise Library & Prescription Module Specification

> **Target Platform:** Spring Boot 4.x (Java 21+) + React 19 with TypeScript strict mode and Vite (Function components only)  
> **Source Platform:** Laravel 13.x (PHP 8.3)  
> **Database:** MySQL 8.0 / PostgreSQL 16 / Oracle 21c (Dialect-agnostic JPA + JPQL)  
> **Source Reference:** Laravel `Exercise`, `ExerciseRoutine`, `ExercisePrescription` Models and Controllers  
> **Core Entities:** `exercises`, `exercise_routines`, `exercise_prescriptions` tables

---

## 1. Module Overview

The Exercise Library module provides a standardized catalog of therapeutic exercises and a prescription workflow enabling therapists to assign individualized home exercise programs to patients. It serves as the clinical foundation for treatment continuity between in-clinic sessions and home-based rehabilitation.

### 1.1 Scope

- **Exercise Catalog**: Master repository of physiotherapy exercises with categorization by body region, clinical category, difficulty level, and multimedia support (images/videos)
- **Prescription Engine**: Therapist-to-patient assignment of exercises with specific dosage parameters (sets, repetitions, hold duration, daily frequency)
- **Adherence Tracking**: Recording of exercises performed during treatment sessions via `exercises_done` field
- **Role-Based Access**: All authenticated staff can browse the library; only Therapists and Admins can prescribe exercises

### 1.2 Key Design Decisions

| Decision | Implementation |
|----------|----------------|
| **No Routine/Template Layer** | Unlike the plan's assumption of `exercise_routines` and `exercise_prescriptions` tables, the actual implementation uses a flat model: exercises are prescribed individually to patients. Each `PrescribedExercise` row = one exercise + one patient + dosage parameters. |
| **Prescription = Active Care Plan Item** | `is_active` flag on `PrescribedExercise` indicates current home program items. Deactivation = exercise removed from patient's active regimen. |
| **Session Logging is Free-Text** | `TreatmentSession.exercises_done` is a text/array field capturing what was actually performed (not a structured link to prescriptions). This allows therapists to record ad-hoc exercises or modifications. |
| **Multimedia-First** | Exercises support `image_url` and `video_url` for patient education — critical for unsupervised home adherence. |

### 1.3 Data Model Summary

```
exercises (Master Catalog)
    ├── id (PK)
    ├── name
    ├── target_body_part: Cervical | Lumbar | Knee | Shoulder | Hip | Ankle | Elbow | Wrist | General
    ├── category: strengthening | stretching | mobility | balance | aerobic | postural
    ├── difficulty_level: beginner | intermediate | advanced
    ├── instructions (text)
    ├── precautions (text, nullable)
    ├── image_url (nullable)
    ├── video_url (nullable)
    ├── is_active (boolean)
    └── timestamps

prescribed_exercises (Patient-Specific Prescriptions)
    ├── id (PK)
    ├── patient_id (FK → patients, CASCADE DELETE)
    ├── therapist_id (FK → users, CASCADE DELETE)
    ├── exercise_id (FK → exercises, CASCADE DELETE)
    ├── sets (integer, default 3)
    ├── repetitions (integer, default 10)
    ├── hold_seconds (integer, default 5)
    ├── frequency_times_daily (integer, default 2)
    ├── notes (nullable)
    ├── is_active (boolean, default true)
    └── timestamps
```

---

## 2. API Endpoints

### 2.1 Exercise Catalog (Public to All Authenticated Roles)

| Method | Endpoint | Description | Query Parameters |
|--------|----------|-------------|------------------|
| `GET` | `/api/v1/exercises` | Paginated, filterable exercise library | `page`, `size`, `target_body_part`, `category`, `difficulty_level`, `search`, `is_active` |
| `GET` | `/api/v1/exercises/{id}` | Single exercise detail with multimedia | — |
| `POST` | `/api/v1/exercises` | Create exercise (Admin only) | Body: ExerciseCreateDTO |
| `PUT` | `/api/v1/exercises/{id}` | Update exercise (Admin only) | Body: ExerciseUpdateDTO |
| `DELETE` | `/api/v1/exercises/{id}` | Soft delete / deactivate (Admin only) | — |

**Filter Definitions**:
- `target_body_part`: Exact match from enum: `Cervical`, `Lumbar`, `Knee`, `Shoulder`, `Hip`, `Ankle`, `Elbow`, `Wrist`, `General`
- `category`: Exact match from enum: `strengthening`, `stretching`, `mobility`, `balance`, `aerobic`, `postural`
- `difficulty_level`: Exact match from enum: `beginner`, `intermediate`, `advanced`
- `search`: Case-insensitive partial match on `name`, `instructions`, `target_body_part`
- `is_active`: Boolean (default `true` for non-admin; admin can see all)

**Pagination**: Default page size 12, max 50. Response includes `totalElements`, `totalPages`, `currentPage`, `pageSize`.

### 2.2 Prescription Management (Therapist + Admin)

| Method | Endpoint | Description | Request Body |
|--------|----------|-------------|--------------|
| `GET` | `/api/v1/patients/{patientId}/prescriptions` | Active prescriptions for a patient | Query: `is_active` (default true) |
| `GET` | `/api/v1/patients/{patientId}/prescriptions/history` | All prescriptions (including inactive) | — |
| `POST` | `/api/v1/prescriptions` | Prescribe exercise to patient | `PrescriptionCreateDTO` |
| `PUT` | `/api/v1/prescriptions/{id}` | Update prescription parameters | `PrescriptionUpdateDTO` |
| `PATCH` | `/api/v1/prescriptions/{id}/deactivate` | Deactivate (remove from active home program) | — |
| `PATCH` | `/api/v1/prescriptions/{id}/reactivate` | Reactivate prescription | — |
| `DELETE` | `/api/v1/prescriptions/{id}` | Hard delete (Admin only, audit logged) | — |

### 2.3 Session Exercise Logging (Therapist + Admin)

| Method | Endpoint | Description |
|--------|----------|-------------|
| `POST` | `/api/v1/sessions/{sessionId}/exercises-done` | Record exercises performed in a session |
| `GET` | `/api/v1/patients/{patientId}/exercise-history` | Aggregated view of exercises done across sessions |

---

## 3. Data Transfer Objects (DTOs)

### 3.1 Exercise DTOs

```java
// ExerciseResponseDTO - Library list item
public record ExerciseResponseDTO(
    Long id,
    String name,
    String targetBodyPart,        // Enum: CERVICAL, LUMBAR, KNEE, SHOULDER, HIP, ANKLE, ELBOW, WRIST, GENERAL
    String category,              // Enum: STRENGTHENING, STRETCHING, MOBILITY, BALANCE, AEROBIC, POSTURAL
    String difficultyLevel,       // Enum: BEGINNER, INTERMEDIATE, ADVANCED
    String instructions,
    String precautions,
    String imageUrl,
    String videoUrl,
    Boolean isActive,
    LocalDateTime createdAt,
    LocalDateTime updatedAt
) {}

// ExerciseDetailDTO - Full detail for prescription form
public record ExerciseDetailDTO(
    Long id,
    String name,
    String targetBodyPart,
    String category,
    String difficultyLevel,
    String instructions,
    String precautions,
    String imageUrl,
    String videoUrl,
    Boolean isActive,
    LocalDateTime createdAt,
    LocalDateTime updatedAt
) {}

// ExerciseCreateDTO / ExerciseUpdateDTO (Admin only)
public record ExerciseCreateDTO(
    @NotBlank String name,
    @NotNull TargetBodyPart targetBodyPart,
    @NotNull Category category,
    @NotNull DifficultyLevel difficultyLevel,
    @NotBlank String instructions,
    String precautions,
    String imageUrl,
    String videoUrl,
    Boolean isActive
) {}

public record ExerciseUpdateDTO(
    String name,
    TargetBodyPart targetBodyPart,
    Category category,
    DifficultyLevel difficultyLevel,
    String instructions,
    String precautions,
    String imageUrl,
    String videoUrl,
    Boolean isActive
) {}
```

**Enums** (match Laravel migration exactly):
```java
public enum TargetBodyPart { CERVICAL, LUMBAR, KNEE, SHOULDER, HIP, ANKLE, ELBOW, WRIST, GENERAL }
public enum Category { STRENGTHENING, STRETCHING, MOBILITY, BALANCE, AEROBIC, POSTURAL }
public enum DifficultyLevel { BEGINNER, INTERMEDIATE, ADVANCED }
```

### 3.2 Prescription DTOs

```java
// PrescriptionResponseDTO - Patient's active home program item
public record PrescriptionResponseDTO(
    Long id,
    Long exerciseId,
    String exerciseName,
    String targetBodyPart,
    String category,
    String difficultyLevel,
    String exerciseImageUrl,
    String exerciseVideoUrl,
    String exerciseInstructions,
    String exercisePrecautions,
    Integer sets,
    Integer repetitions,
    Integer holdSeconds,
    Integer frequencyTimesDaily,
    String notes,
    Long therapistId,
    String therapistName,
    LocalDateTime prescribedAt,
    Boolean isActive
) {}

// PrescriptionCreateDTO
public record PrescriptionCreateDTO(
    @NotNull Long patientId,
    @NotNull Long therapistId,
    @NotNull Long exerciseId,
    @Min(1) @Max(10) Integer sets,
    @Min(1) @Max(50) Integer repetitions,
    @Min(0) @Max(120) Integer holdSeconds,
    @Min(1) @Max(6) Integer frequencyTimesDaily,
    @Size(max = 255) String notes
) {}

// PrescriptionUpdateDTO (partial update allowed)
public record PrescriptionUpdateDTO(
    @Min(1) @Max(10) Integer sets,
    @Min(1) @Max(50) Integer repetitions,
    @Min(0) @Max(120) Integer holdSeconds,
    @Min(1) @Max(6) Integer frequencyTimesDaily,
    @Size(max = 255) String notes
) {}
```

### 3.3 Session Exercise Logging DTO

```java
// ExercisesDoneRequestDTO - What was performed in a session
public record ExercisesDoneRequestDTO(
    @NotBlank String exercisesDone  // Free-text or JSON array of exercise names/descriptions
) {}

// PatientExerciseHistoryDTO - Aggregated adherence view
public record PatientExerciseHistoryDTO(
    Long patientId,
    String patientName,
    List<SessionExerciseRecordDTO> sessionRecords
) {}

public record SessionExerciseRecordDTO(
    Long sessionId,
    LocalDate sessionDate,
    String exercisesDone,           // From TreatmentSession.exercises_done
    Integer sessionNumber,
    String therapistName
) {}
```

---

## 4. Business Rules

### 4.1 Exercise Catalog Rules

| Rule | Description |
|------|-------------|
| **BR-EX-01** | Exercise `name` must be unique within same `target_body_part` + `category` combination (composite logical uniqueness) |
| **BR-EX-02** | Only Admin can create/update/delete exercises. Therapists/Receptionists have read-only access. |
| **BR-EX-03** | Soft delete via `is_active = false`. Hard delete only if zero `PrescribedExercise` references exist. |
| **BR-EX-04** | `image_url` and `video_url` must be valid HTTPS URLs if provided. Max 2048 chars. |
| **BR-EX-05** | Default `difficulty_level = BEGINNER`, `category = STRENGTHENING`, `is_active = true` |

### 4.2 Prescription Rules

| Rule | Description |
|------|-------------|
| **BR-PX-01** | Only Therapist (who owns the prescription) or Admin can create/update/deactivate prescriptions. |
| **BR-PX-02** | A patient cannot have duplicate active prescriptions for the same `exercise_id` (unique constraint: `patient_id` + `exercise_id` + `is_active = true`). |
| **BR-PX-03** | `sets`: 1–10, `repetitions`: 1–50, `hold_seconds`: 0–120, `frequency_times_daily`: 1–6. Enforced at DB (CHECK constraints) and API validation. |
| **BR-PX-04** | Deactivating a prescription (`is_active = false`) removes it from patient's current home program but preserves history. |
| **BR-PX-05** | Prescription `therapist_id` defaults to authenticated therapist; Admin can assign to any therapist. |
| **BR-PX-06** | When a patient is discharged (`status = discharged`), all active prescriptions auto-deactivate via domain event. |

### 4.3 Session Logging Rules

| Rule | Description |
|------|-------------|
| **BR-SL-01** | `TreatmentSession.exercises_done` is free-text/JSON — no foreign key to `prescribed_exercises`. Allows recording ad-hoc exercises. |
| **BR-SL-02** | Therapist can only log exercises for their own sessions. Admin can log for any session. |
| **BR-SL-03** | `exercises_done` should capture: exercise names performed, any modifications to prescribed parameters, patient-reported difficulty. |

### 4.4 Adherence & Reporting Rules

| Rule | Description |
|------|-------------|
| **BR-AD-01** | Adherence % = (Sessions where prescribed exercises appear in `exercises_done`) / (Total sessions in period) × 100. Fuzzy text matching on exercise names. |
| **BR-AD-02** | Missed session alert: If patient has active prescriptions but > 7 days since last session with exercises logged, flag for therapist review. |

---

## 5. Exercise Catalog - Master Data

### 5.1 Standardized Taxonomy

The exercise catalog uses a fixed taxonomy to enable filtering and clinical decision support.

#### 5.1.1 Target Body Parts (Enum)
| Value | Display | Clinical Context |
|-------|---------|------------------|
| `CERVICAL` | Cervical (Neck) | Neck pain, whiplash, cervicogenic headache |
| `LUMBAR` | Lumbar (Lower Back & Core) | Low back pain, disc herniation, post-surgical |
| `KNEE` | Knee & Quadriceps | ACL rehab, OA, patellofemoral pain |
| `SHOULDER` | Shoulder & Rotator Cuff | Rotator cuff repair, impingement, instability |
| `HIP` | Hip & Gluteal | THR rehab, gluteal tendinopathy, FAI |
| `ANKLE` | Ankle & Foot | Ankle sprain, Achilles tendinopathy, plantar fasciitis |
| `ELBOW` | Elbow & Forearm | Tennis/golfer's elbow, post-fracture |
| `WRIST` | Wrist & Hand | Carpal tunnel, post-fracture, tendonitis |
| `GENERAL` | General / Full Body | Cardiovascular, breathing, global mobility |

#### 5.1.2 Categories (Enum)
| Value | Display | Clinical Purpose |
|-------|---------|------------------|
| `STRENGTHENING` | Strengthening | Muscle force production, hypertrophy |
| `STRETCHING` | Stretching | Tissue extensibility, ROM improvement |
| `MOBILITY` | Mobility / Range of Motion | Joint arthrokinematics, capsular mobility |
| `BALANCE` | Balance / Proprioception | Neuromuscular control, fall prevention |
| `AEROBIC` | Aerobic / Cardiovascular | Endurance, metabolic conditioning |
| `POSTURAL` | Postural Correction | Alignment, motor control re-education |

#### 5.1.3 Difficulty Levels (Enum)
| Value | Display | Clinical Progression |
|-------|---------|---------------------|
| `BEGINNER` | Beginner | Low load, supported, basic motor patterns |
| `INTERMEDIATE` | Intermediate | Moderate load, less support, compound movements |
| `ADVANCED` | Advanced | High load, unstable surfaces, sport-specific |

### 5.2 Seed Data Requirements

The system must ship with a minimum viable exercise library (≥ 50 exercises) covering all body parts × categories × difficulties. Example seed entries:

| Name | Target | Category | Difficulty | Key Instruction |
|------|--------|----------|------------|-----------------|
| Chin Tuck | CERVICAL | POSTURAL | BEGINNER | "Retract chin horizontally, hold 5s" |
| Cat-Camel | LUMBAR | MOBILITY | BEGINNER | "Alternate spinal flexion/extension on hands-knees" |
| Bridges | LUMBAR | STRENGTHENING | BEGINNER | "Supine, lift pelvis, squeeze glutes" |
| Clamshells | HIP | STRENGTHENING | BEGINNER | "Side-lying, knees bent, abduct top knee" |
| Wall Slides | SHOULDER | MOBILITY | BEGINNER | "Supine, slide arms overhead on wall" |
| Heel Slides | KNEE | MOBILITY | BEGINNER | "Supine, slide heel to buttock" |
| Standing Calf Raise | ANKLE | STRENGTHENING | BEGINNER | "Rise onto toes, controlled lower" |

---

## 6. Prescription Workflow

### 6.1 Prescribing Flow (Therapist → Patient)

```
1. Therapist opens Patient EMR → "Exercise Library" tab
2. Filters catalog by target_body_part / category / difficulty
3. Clicks "Prescribe" on exercise card → Inline form expands
4. Selects patient (pre-filled if from patient view), therapist (pre-filled)
5. Enters dosage: sets × reps, hold seconds, frequency/day
6. Adds clinical notes (optional): "Progress to 3×15 when pain < 3/10"
7. Submits → POST /api/v1/prescriptions
8. Success → Patient's active prescription list updated in real-time
```

### 6.2 Prescription Parameters Mapping

| Parameter | Laravel Field | Spring Field | Default | Range | Clinical Meaning |
|-----------|---------------|--------------|---------|-------|------------------|
| Sets | `sets` | `sets` | 3 | 1–10 | Number of bout clusters per session |
| Repetitions | `repetitions` | `repetitions` | 10 | 1–50 | Reps per set |
| Hold (seconds) | `hold_seconds` | `holdSeconds` | 5 | 0–120 | Isometric hold duration (0 = dynamic) |
| Frequency/Day | `frequency_times_daily` | `frequencyTimesDaily` | 2 | 1–6 | Sessions per 24h (e.g., BID = 2) |

**Total Daily Volume** = `sets × repetitions × frequencyTimesDaily` (for strengthening)  
**Total Daily Time** ≈ `sets × (repetitions × 3s + holdSeconds + rest)` minutes

### 6.3 Prescription Lifecycle

```
CREATED (is_active=true) 
    │
    ├── UPDATED (parameters changed) ──► ACTIVE
    │
    ├── DEACTIVATED (is_active=false) ──► INACTIVE (archived)
    │       │
    │       └── REACTIVATED ──► ACTIVE
    │
    └── DELETED (Admin only, hard delete) ──► GONE (audit logged)
```

---

## 7. Adherence Tracking & Session Integration

### 7.1 Treatment Session Logging

During session recording (`POST /api/v1/sessions`), therapist documents:
- `modalities_used`: JSON array of modality codes (e.g., `["US", "TENS", "MANUAL"]`)
- `exercises_done`: **Free-text field** capturing exercises performed

**Format Recommendation for `exercises_done`**:
```json
[
  {"exercise": "Chin Tuck", "sets": 3, "reps": 10, "hold": 5, "notes": "Pain-free"},
  {"exercise": "Cat-Camel", "sets": 2, "reps": 15, "hold": 0, "notes": "Improved ROM"}
]
```
*Or plain text:* "Chin Tuck 3×10×5s, Cat-Camel 2×15, Wall Slides 3×12"

### 7.2 Adherence Calculation (Analytics)

**Adherence Score per Prescription**:
```
For each active prescription P for patient:
  totalSessionsInPeriod = count(TreatmentSession where patient_id = P.patient_id 
                                and session_date between periodStart and periodEnd)
  sessionsWithExercise = count(TreatmentSession where patient_id = P.patient_id 
                              and session_date in period
                              and exercises_done CONTAINS P.exercise_name fuzzy)
  adherencePct = (sessionsWithExercise / totalSessionsInPeriod) * 100
```

**Patient-Level Adherence**: Average of all active prescription adherence scores.

**Alert Threshold**: `adherencePct < 60%` OR `daysSinceLastLoggedExercise > 7` → Flag for therapist.

---

## 8. Frontend Components (React)

### 8.1 Exercise Library Page (`/exercises`)

**Layout**: Filter sidebar (collapsible on mobile) + Responsive grid of exercise cards

**Components**:
| Component | Responsibility |
|-----------|----------------|
| `ExerciseFilters` | Target body part (select), Category (select), Difficulty (select), Search (debounced input), Reset button |
| `ExerciseCard` | Display: name, badges (target, category, difficulty), instructions preview, precautions alert, media thumbnail, **inline PrescriptionForm** |
| `PrescriptionForm` | Expandable form within card: patient select, therapist select (pre-filled), sets/reps/hold/frequency inputs, notes, submit button |
| `Pagination` | Page navigation with page size selector (12/24/48) |

**State Management**:
- Filter state in URL query params (shareable/bookmarkable)
- Optimistic UI for prescription submit (disable button, show spinner)
- Toast notification on success/error

### 8.2 Patient Prescription View (within Patient EMR)

**Location**: `/patients/{id}` → "Home Program" tab/section

**Components**:
| Component | Responsibility |
|-----------|----------------|
| `ActivePrescriptionsList` | Card per prescription: exercise name, thumbnail, dosage summary (3×10×5s BID), therapist, prescribed date, **Deactivate** button |
| `PrescriptionDetailModal` | Click card → Full instructions, precautions, video player, progression notes |
| `AdherenceIndicator` | Visual: green/yellow/red dot + % per prescription based on recent sessions |
| `AddPrescriptionButton` | Opens Exercise Library in modal with patient pre-selected |

### 8.3 Session Exercise Logging (within Session Form)

**Location**: `/sessions/create?patient_id={id}` → "Exercises Performed" section

**Components**:
| Component | Responsibility |
|-----------|----------------|
| `ExercisesDoneEditor` | Rich text / structured input for `exercises_done`. Autocomplete from patient's active prescriptions. |
| `PrescribedExercisesPicker` | Checklist of patient's active prescriptions → quick-add to `exercises_done` with one click |
| `ExerciseSearch` | Search full library to log ad-hoc exercises not in prescription |

---

## 9. Search & Filter Specifications

### 9.1 Exercise Library Search

| Filter | Type | API Param | UI Control |
|--------|------|-----------|------------|
| Target Body Part | Enum exact | `target_body_part` | Select dropdown (9 options + "All") |
| Category | Enum exact | `category` | Select dropdown (6 options + "All") |
| Difficulty | Enum exact | `difficulty_level` | Select dropdown (3 options + "All") |
| Keyword Search | Text partial | `search` | Debounced text input (300ms) |
| Active Only | Boolean | `is_active` | Toggle (default ON, Admin sees all) |

**Sort Options**: `name ASC|DESC`, `target_body_part`, `category`, `difficulty_level`, `createdAt DESC` (default)

### 9.2 Patient Prescription Filters

| Filter | Type | API Param |
|--------|------|-----------|
| Active Only | Boolean | `is_active` (default true) |
| By Therapist | ID | `therapist_id` |
| By Body Part | Enum | `target_body_part` (via exercise join) |
| Date Range | ISO dates | `prescribed_from`, `prescribed_to` |

---

## 10. Integration Events

| Event | Trigger | Payload | Consumers |
|-------|---------|---------|-----------|
| `ExercisePrescribed` | `POST /prescriptions` success | `{prescriptionId, patientId, exerciseId, therapistId, prescribedAt, dosage}` | NotificationService (patient push), Analytics (adherence baseline), AuditLog |
| `PrescriptionDeactivated` | `PATCH /prescriptions/{id}/deactivate` | `{prescriptionId, patientId, deactivatedAt, deactivatedBy}` | NotificationService, Analytics |
| `PrescriptionReactivated` | `PATCH /prescriptions/{id}/reactivate` | `{prescriptionId, patientId, reactivatedAt}` | Analytics |
| `ExercisesLogged` | `POST /sessions/{id}/exercises-done` | `{sessionId, patientId, therapistId, exercisesDone, loggedAt}` | Analytics (adherence calc), TreatmentPlan (progress tracking) |
| `ExerciseCreated` | `POST /exercises` (Admin) | `{exerciseId, name, targetBodyPart, category}` | SearchIndex, AuditLog |
| `ExerciseUpdated` | `PUT /exercises/{id}` (Admin) | `{exerciseId, changedFields}` | SearchIndex, AuditLog |

**Event Format**: CloudEvents v1.0 over message broker (Kafka/RabbitMQ). All events include `eventId`, `eventType`, `timestamp`, `source`.

---

## 11. Data Migration: Laravel → Spring JPA

### 11.1 Entity Mapping

```java
// Exercise.java
@Entity
@Table(name = "exercises", indexes = {
    @Index(name = "idx_exercises_target_category", columnList = "target_body_part, category"),
    @Index(name = "idx_exercises_active", columnList = "is_active")
})
public class Exercise {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 255)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(name = "target_body_part", nullable = false, length = 50)
    private TargetBodyPart targetBodyPart;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 50)
    private Category category;

    @Enumerated(EnumType.STRING)
    @Column(name = "difficulty_level", nullable = false, length = 20)
    private DifficultyLevel difficultyLevel = DifficultyLevel.BEGINNER;

    @Column(columnDefinition = "TEXT", nullable = false)
    private String instructions;

    @Column(columnDefinition = "TEXT")
    private String precautions;

    @Column(name = "image_url", length = 2048)
    private String imageUrl;

    @Column(name = "video_url", length = 2048)
    private String videoUrl;

    @Column(name = "is_active", nullable = false)
    private Boolean isActive = true;

    @CreatedDate
    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @LastModifiedDate
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    @OneToMany(mappedBy = "exercise", fetch = FetchType.LAZY)
    private List<PrescribedExercise> prescribedExercises = new ArrayList<>();
}

// PrescribedExercise.java
@Entity
@Table(name = "prescribed_exercises", 
    uniqueConstraints = @UniqueConstraint(
        name = "uk_prescribed_patient_exercise_active",
        columnNames = {"patient_id", "exercise_id", "is_active"}
    ),
    indexes = {
        @Index(name = "idx_prescribed_patient_active", columnList = "patient_id, is_active"),
        @Index(name = "idx_prescribed_therapist", columnList = "therapist_id"),
        @Index(name = "idx_prescribed_exercise", columnList = "exercise_id")
    })
public class PrescribedExercise {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "patient_id", nullable = false,
        foreignKey = @ForeignKey(name = "fk_prescribed_patient", 
            foreignKeyDefinition = "FOREIGN KEY (patient_id) REFERENCES patients(id) ON DELETE CASCADE"))
    private Patient patient;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "therapist_id", nullable = false,
        foreignKey = @ForeignKey(name = "fk_prescribed_therapist",
            foreignKeyDefinition = "FOREIGN KEY (therapist_id) REFERENCES users(id) ON DELETE CASCADE"))
    private User therapist;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "exercise_id", nullable = false,
        foreignKey = @ForeignKey(name = "fk_prescribed_exercise",
            foreignKeyDefinition = "FOREIGN KEY (exercise_id) REFERENCES exercises(id) ON DELETE CASCADE"))
    private Exercise exercise;

    @Column(nullable = false)
    private Integer sets = 3;

    @Column(name = "repetitions", nullable = false)
    private Integer repetitions = 10;

    @Column(name = "hold_seconds", nullable = false)
    private Integer holdSeconds = 5;

    @Column(name = "frequency_times_daily", nullable = false)
    private Integer frequencyTimesDaily = 2;

    @Column(length = 255)
    private String notes;

    @Column(name = "is_active", nullable = false)
    private Boolean isActive = true;

    @CreatedDate
    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @LastModifiedDate
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;
}
```

### 11.2 CHECK Constraints (Database-Level)

```sql
-- PrescribedExercise constraints
ALTER TABLE prescribed_exercises ADD CONSTRAINT chk_prescribed_sets 
    CHECK (sets BETWEEN 1 AND 10);
ALTER TABLE prescribed_exercises ADD CONSTRAINT chk_prescribed_reps 
    CHECK (repetitions BETWEEN 1 AND 50);
ALTER TABLE prescribed_exercises ADD CONSTRAINT chk_prescribed_hold 
    CHECK (hold_seconds BETWEEN 0 AND 120);
ALTER TABLE prescribed_exercises ADD CONSTRAINT chk_prescribed_frequency 
    CHECK (frequency_times_daily BETWEEN 1 AND 6);
```

### 11.3 JPA Repositories

```java
public interface ExerciseRepository extends JpaRepository<Exercise, Long> {
    Page<Exercise> findByIsActiveTrueAndTargetBodyPartAndCategory(
        TargetBodyPart target, Category category, Pageable pageable);
    
    Page<Exercise> findByIsActiveTrueAndSearchTerm(
        String searchTerm, Pageable pageable); // Custom @Query with OR on name/instructions
    
    @Query("SELECT e FROM Exercise e WHERE e.isActive = true " +
           "AND (:target IS NULL OR e.targetBodyPart = :target) " +
           "AND (:category IS NULL OR e.category = :category) " +
           "AND (:difficulty IS NULL OR e.difficultyLevel = :difficulty) " +
           "AND (:search IS NULL OR LOWER(e.name) LIKE %:search% OR LOWER(e.instructions) LIKE %:search%)")
    Page<Exercise> findWithFilters(
        @Param("target") TargetBodyPart target,
        @Param("category") Category category,
        @Param("difficulty") DifficultyLevel difficulty,
        @Param("search") String search,
        Pageable pageable);
}

public interface PrescribedExerciseRepository extends JpaRepository<PrescribedExercise, Long> {
    List<PrescribedExercise> findByPatientIdAndIsActiveTrue(Long patientId);
    
    List<PrescribedExercise> findByPatientIdAndIsActiveFalse(Long patientId);
    
    @Query("SELECT pe FROM PrescribedExercise pe " +
           "WHERE pe.patient.id = :patientId " +
           "AND pe.isActive = :isActive " +
           "AND (:therapistId IS NULL OR pe.therapist.id = :therapistId) " +
           "AND (:target IS NULL OR pe.exercise.targetBodyPart = :target)")
    List<PrescribedExercise> findByPatientWithFilters(
        @Param("patientId") Long patientId,
        @Param("isActive") Boolean isActive,
        @Param("therapistId") Long therapistId,
        @Param("target") TargetBodyPart target);
    
    // For adherence analytics
    @Query("SELECT pe FROM PrescribedExercise pe " +
           "WHERE pe.patient.id = :patientId AND pe.isActive = true")
    List<PrescribedExercise> findActiveByPatientId(@Param("patientId") Long patientId);
}
```

---

## 12. Audit & Compliance

### 12.1 Audit Trail Requirements

| Entity | Events Tracked | Retention |
|--------|----------------|-----------|
| `exercises` | CREATE, UPDATE (field-level diff), SOFT_DELETE, HARD_DELETE | 7 years |
| `prescribed_exercises` | CREATE, UPDATE (dosage changes), DEACTIVATE, REACTIVATE, DELETE | 7 years |

**Audit Fields Captured**:
- `event_id` (UUID), `entity_type`, `entity_id`, `action`, `changed_by` (user_id), `changed_at`, `old_values` (JSON), `new_values` (JSON), `ip_address`, `user_agent`

### 12.2 Clinical Documentation Standards

- Every prescription must have `therapist_id` (accountability)
- `notes` field should capture clinical reasoning: "Progressing from 3×10 to 3×15 as VAS improved from 6→3"
- `exercises_done` in sessions should reflect actual performance for medico-legal record

### 12.3 Data Privacy

- Exercise library (master data) = non-PHI, accessible to all staff
- Prescriptions = PHI, scoped to patient's care team (treating therapist, admin)
- Adherence analytics = aggregated/de-identified for quality improvement

---

## 13. Security & RBAC Enforcement

| Endpoint | Allowed Roles | Spring Security |
|----------|---------------|-----------------|
| `GET /api/v1/exercises` | ALL (authenticated) | `@PreAuthorize("isAuthenticated()")` |
| `GET /api/v1/exercises/{id}` | ALL | `@PreAuthorize("isAuthenticated()")` |
| `POST /api/v1/exercises` | ADMIN | `@PreAuthorize("hasRole('ADMIN')")` |
| `PUT /api/v1/exercises/{id}` | ADMIN | `@PreAuthorize("hasRole('ADMIN')")` |
| `DELETE /api/v1/exercises/{id}` | ADMIN | `@PreAuthorize("hasRole('ADMIN')")` |
| `GET /api/v1/patients/{id}/prescriptions` | ADMIN, THERAPIST (own patients), RECEPTIONIST | `@PreAuthorize("hasAnyRole('ADMIN','THERAPIST','RECEPTIONIST') and @patientAccess.canView(#patientId)")` |
| `POST /api/v1/prescriptions` | ADMIN, THERAPIST | `@PreAuthorize("hasAnyRole('ADMIN','THERAPIST')")` |
| `PUT /api/v1/prescriptions/{id}` | ADMIN, THERAPIST (owner) | `@PreAuthorize("hasRole('ADMIN') or @prescriptionAccess.isOwner(#id, authentication.principal.id)")` |
| `PATCH /api/v1/prescriptions/{id}/deactivate` | ADMIN, THERAPIST (owner) | Same as UPDATE |
| `DELETE /api/v1/prescriptions/{id}` | ADMIN | `@PreAuthorize("hasRole('ADMIN')")` |

---

## 14. OpenAPI 3.1 Snippets

```yaml
paths:
  /api/v1/exercises:
    get:
      summary: List exercises with filters
      security: [{ bearerAuth: [] }]
      parameters:
        - $ref: '#/components/parameters/page'
        - $ref: '#/components/parameters/size'
        - name: target_body_part
          in: query
          schema: { type: string, enum: [CERVICAL, LUMBAR, KNEE, SHOULDER, HIP, ANKLE, ELBOW, WRIST, GENERAL] }
        - name: category
          in: query
          schema: { type: string, enum: [STRENGTHENING, STRETCHING, MOBILITY, BALANCE, AEROBIC, POSTURAL] }
        - name: difficulty_level
          in: query
          schema: { type: string, enum: [BEGINNER, INTERMEDIATE, ADVANCED] }
        - name: search
          in: query
          schema: { type: string }
        - name: is_active
          in: query
          schema: { type: boolean, default: true }
      responses:
        '200':
          description: Paginated exercise list
          content:
            application/json:
              schema:
                $ref: '#/components/schemas/PageExerciseResponseDTO'

  /api/v1/prescriptions:
    post:
      summary: Prescribe exercise to patient
      security: [{ bearerAuth: [] }]
      requestBody:
        required: true
        content:
          application/json:
            schema:
              $ref: '#/components/schemas/PrescriptionCreateDTO'
      responses:
        '201':
          description: Prescription created
          content:
            application/json:
              schema:
                $ref: '#/components/schemas/PrescriptionResponseDTO'
        '409':
          description: Duplicate active prescription for same patient+exercise
        '403':
          description: Therapist not authorized for this patient
```

---

## 15. Checklist for Spring Boot Implementation

- [ ] Exercise entity with enums matching Laravel taxonomy exactly
- [ ] PrescribedExercise entity with composite unique constraint (patient+exercise+active)
- [ ] CHECK constraints on dosage parameters at DB level
- [ ] ExerciseRepository with dynamic filter query
- [ ] PrescribedExerciseRepository with patient-scoped queries
- [ ] ExerciseController with paginated, filterable GET
- [ ] PrescriptionController with CRUD + deactivate/reactivate
- [ ] Service layer: duplicate prescription prevention, adherence calculation
- [ ] Event publishing for ExercisePrescribed, PrescriptionDeactivated, ExercisesLogged
- [ ] Spring Security method-level annotations per RBAC matrix
- [ ] OpenAPI documentation with enums and validation constraints
- [ ] Integration tests: filter combinations, prescription uniqueness, adherence calc
- [ ] Flyway migration scripts matching Laravel schema + constraints
- [ ] Seed data: ≥50 exercises covering all body parts × categories × difficulties