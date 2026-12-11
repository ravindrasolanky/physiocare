# PhysioCare - Treatment Sessions & Clinical Documentation Module Specification

> **Target Platform:** Spring Boot 4.x (Java 21+) + React 19 with TypeScript strict mode and Vite (Function components only)  
> **Source Platform:** Laravel 13.x (PHP 8.3)  
> **Database:** MySQL 8.0 / PostgreSQL 16 / Oracle 21c (Dialect-agnostic JPA + JPQL)  
> **Source Reference:** Laravel `TreatmentSession` Model, `TreatmentSessionsController`, Blade Views (`sessions/create`, `edit`, `show`)  
> **Core Entity:** `treatment_sessions` table - Clinical encounter + Billing nexus

---

## 1. Module Overview

The Treatment Sessions module is the **clinical-financial nexus** of PhysioCare. Every completed appointment results in a Treatment Session that captures:
- **Clinical Data:** SOAP notes, VAS pain scores, modalities applied, exercises performed
- **Billing Determination:** Pay-per-session vs Package deduction decision
- **Treatment Plan Progress:** Session counter increment, milestone tracking
- **Audit Trail:** Immutable clinical record with therapist attribution

### Critical Design Principle:
**Once `COMPLETED`, a Treatment Session is IMMUTABLE.** Only Admin can amend via audit-logged correction.

---

## 2. API Endpoints

### 2.1 Session Lifecycle

| Method | Endpoint | Description | Roles | Response DTO |
| :--- | :--- | :--- | :--- | :--- |
| `GET` | `/api/v1/treatment-sessions` | Paginated, filterable list | ADMIN, THERAPIST | `Page<SessionListDTO>` |
| `GET` | `/api/v1/treatment-sessions/{id}` | Full session detail (clinical + billing) | ADMIN, THERAPIST | `SessionDetailDTO` |
| `POST` | `/api/v1/treatment-sessions` | Start new session (from appointment or standalone) | ADMIN, THERAPIST | `SessionDetailDTO` |
| `PUT` | `/api/v1/treatment-sessions/{id}` | Update clinical notes (DRAFT only) | ADMIN, THERAPIST | `SessionDetailDTO` |
| `PATCH` | `/api/v1/treatment-sessions/{id}/complete` | Finalize session → trigger billing/package deduction | ADMIN, THERAPIST | `SessionCompletionResultDTO` |
| `DELETE` | `/api/v1/treatment-sessions/{id}` | Delete DRAFT session only | ADMIN | `204 No Content` |

### 2.2 Session from Appointment (Primary Flow)
```
POST /api/v1/appointments/{appointmentId}/start-session
```
Creates session in `DRAFT` status linked to appointment, pre-populates patient/therapist/service.

### 2.3 Standalone Session (Walk-in / Admin)
```
POST /api/v1/treatment-sessions
{
  "patientId": 123,
  "therapistId": 5,
  "treatmentPlanId": 8,          // Optional
  "sessionDate": "2026-12-10",
  "billingType": "PER_SESSION"   // PER_SESSION or PACKAGE_DEDUCTION
}
```

---

## 3. Data Transfer Objects (DTOs)

### 3.1 SessionListDTO (Therapist Dashboard)
```json
{
  "id": 789,
  "sessionNumber": 4,
  "patient": {
    "id": 123,
    "patientUid": "PHY-2026-0042",
    "fullName": "Rajesh Kumar"
  },
  "therapist": {
    "id": 5,
    "name": "Dr. Priya Sharma"
  },
  "sessionDate": "2026-12-10",
  "startTime": "10:30",
  "endTime": "11:20",
  "currentPainVas": 4,
  "previousPainVas": 7,
  "modalitiesUsed": ["IFT", "TRACTION", "MANUAL_THERAPY"],
  "billingType": "PACKAGE_DEDUCTION",
  "paymentStatus": "PACKAGE_COVERED",
  "status": "COMPLETED",
  "treatmentPlanProgress": "4/12",
  "createdAt": "2026-12-10T10:30:00Z"
}
```

### 3.2 SessionDetailDTO (Full Clinical Record)
```json
{
  "id": 789,
  "sessionNumber": 4,
  "patientId": 123,
  "therapistId": 5,
  "treatmentPlanId": 8,
  "appointmentId": 456,
  "patientPackageId": 8,
  "sessionDate": "2026-12-10",
  "startTime": "10:30",
  "endTime": "11:20",
  "subjectiveNotes": "Patient reports 40% reduction in radiating pain. Morning stiffness 30 mins.",
  "objectiveFindings": "Lumbar flexion 45° (prev 30°), SLR left 60° (prev 40°), right 80°. Paraspinal spasm reduced.",
  "modalitiesUsed": ["IFT", "TRACTION", "MANUAL_THERAPY"],
  "exercisesDone": "Cat-camel 3x10, Bird-dog 3x8/side, Pelvic tilts 3x15",
  "currentPainVas": 4,
  "painBodyAreas": ["lumbar"],
  "clinicalNotes": "Good response to traction. Continue current protocol. Progress to strengthening next week.",
  "homeAdviceGiven": "Avoid forward bending >30°, use lumbar roll sitting, ice 15min post-activity",
  "nextSessionPlan": "Add core strengthening: plank variations, dead bug. Reduce IFT frequency.",
  "billingType": "PACKAGE_DEDUCTION",
  "paymentStatus": "PACKAGE_COVERED",
  "status": "COMPLETED",
  "completedAt": "2026-12-10T11:25:00Z",
  "createdAt": "2026-12-10T10:30:00Z",
  "updatedAt": "2026-12-10T11:25:00Z"
}
```

### 3.3 Create/Update Session Request (DRAFT)
```json
POST /api/v1/treatment-sessions
PUT /api/v1/treatment-sessions/{id}

{
  "patientId": 123,
  "therapistId": 5,
  "treatmentPlanId": 8,
  "appointmentId": 456,
  "patientPackageId": 8,
  "sessionDate": "2026-12-10",
  "startTime": "10:30",
  "endTime": "11:15",
  "subjectiveNotes": "Patient reports...",
  "objectiveFindings": "Lumbar flexion...",
  "modalitiesUsed": ["IFT", "TRACTION", "MANUAL_THERAPY"],
  "exercisesDone": "Cat-camel 3x10...",
  "currentPainVas": 4,
  "painBodyAreas": ["lumbar"],
  "clinicalNotes": "Good response...",
  "homeAdviceGiven": "Avoid forward bending...",
  "nextSessionPlan": "Add core strengthening...",
  "billingType": "PACKAGE_DEDUCTION"
}
```

### 3.4 Session Completion Request
```json
PATCH /api/v1/treatment-sessions/{id}/complete

{
  "endTime": "11:20",                    // Required: actual end time
  "currentPainVas": 4,                   // Required: post-treatment VAS
  "painBodyAreas": ["lumbar"],           // Required if settings.enablePainBodyAreaRequired
  "modalitiesUsed": ["IFT", "TRACTION"], // Required if settings.enableModalitiesRequired
  "clinicalNotes": "Session summary...", // Required
  "confirmBillingType": "PACKAGE_DEDUCTION" // Must match draft or explicit override
}
```

### 3.5 Session Completion Result
```json
{
  "session": { ...SessionDetailDTO... },
  "billingOutcome": {
    "type": "PACKAGE_DEDUCTION",
    "patientPackage": {
      "id": 8,
      "packageName": "12 Session Package",
      "usedSessions": 4,
      "remainingSessions": 8,
      "status": "ACTIVE"
    },
    "invoiceGenerated": false
  },
  "treatmentPlanProgress": {
    "planId": 8,
    "completedSessions": 4,
    "prescribedSessions": 12,
    "progressPercent": 33,
    "status": "ACTIVE"
  },
  "nextAppointmentSuggestion": {
    "recommendedDate": "2026-12-13",
    "reason": "Frequency: 3x/week"
  }
}
```

---

## 4. Business Rules & Validation

### 4.1 Session Status State Machine
```
DRAFT (editable)
  ├─ COMPLETE → COMPLETED (immutable)
  └─ DELETE → DELETED

COMPLETED (immutable)
  └─ ADMIN_AMEND → AMENDED (audit logged, new version)

DELETED, AMENDED → TERMINAL
```

### 4.2 Session Number Assignment
- **Within Treatment Plan:** Sequential 1, 2, 3... `sessionNumber`
- **Standalone:** Global daily sequence or null
- **Auto-assigned on COMPLETE** if not set

### 4.3 VAS Pain Scale Validation
- Range: **0-10** (integer)
- **Required on COMPLETE** if `settings.enablePainBodyAreaRequired = true`
- **Clinical Rule:** `currentPainVas` should be ≤ `previousPainVas + 2` (flag if worse)

### 4.4 Modalities Master List Validation
```java
// From settings: clinical.modalities_master_list
List<String> ALLOWED_MODALITIES = List.of(
    "IFT", "TENS", "ULTRASOUND", "DRY_NEEDLING", 
    "TRACTION", "MANUAL_THERAPY", "HOT_PACK", "COLD_PACK",
    "PARAFFIN_WAX", "CONTRAST_BATH", "CPM", "BIOFEEDBACK"
);
```
- `modalitiesUsed` array MUST contain only values from master list
- Case-insensitive match, stored as UPPER_SNAKE_CASE

### 4.5 Billing Type Determination (Critical Logic)
| Scenario | `billingType` | Action on COMPLETE |
| :--- | :--- | :--- |
| Patient has **active package** with remaining sessions | `PACKAGE_DEDUCTION` | Deduct 1 session from package (atomic) |
| Patient has **no active package** | `PER_SESSION` | Generate Invoice (Bill Per Session) |
| Patient has package but **therapist overrides** | `PER_SESSION` | Generate Invoice (package preserved) |
| Package **exhausted** mid-treatment | `PER_SESSION` | Auto-switch, generate invoice for this + future |

### 4.6 Package Deduction - Atomic Concurrency Control
```java
@Transactional
@Lock(LockModeType.PESSIMISTIC_WRITE)
public SessionCompletionResult completeSession(Long sessionId, CompleteSessionRequest req) {
    TreatmentSession session = sessionRepository.findById(sessionId).orElseThrow();
    
    // Validate transition
    if (session.getStatus() != SessionStatus.DRAFT) {
        throw new InvalidSessionStateException("Only DRAFT sessions can be completed");
    }
    
    // Update clinical data
    session.setEndTime(req.getEndTime());
    session.setCurrentPainVas(req.getCurrentPainVas());
    session.setPainBodyAreas(req.getPainBodyAreas());
    session.setModalitiesUsed(req.getModalitiesUsed());
    session.setClinicalNotes(req.getClinicalNotes());
    session.setStatus(SessionStatus.COMPLETED);
    session.setCompletedAt(Instant.now());
    
    // BILLING LOGIC
    BillingOutcome billingOutcome;
    if (session.getBillingType() == BillingType.PACKAGE_DEDUCTION) {
        PatientPackage pkg = patientPackageRepository
            .findByIdWithLock(session.getPatientPackageId())  // PESSIMISTIC_WRITE
            .orElseThrow(() -> new PackageNotFoundException());
        
        if (pkg.getUsedSessions() >= pkg.getTotalSessions()) {
            // Package exhausted - fallback to per-session
            session.setBillingType(BillingType.PER_SESSION);
            billingOutcome = generateInvoiceForSession(session);
        } else {
            pkg.setUsedSessions(pkg.getUsedSessions() + 1);
            if (pkg.getUsedSessions() >= pkg.getTotalSessions()) {
                pkg.setStatus(PackageStatus.EXHAUSTED);
            }
            patientPackageRepository.save(pkg);
            session.setPaymentStatus(PaymentStatus.PACKAGE_COVERED);
            billingOutcome = BillingOutcome.packageDeduction(pkg);
        }
    } else {
        billingOutcome = generateInvoiceForSession(session);
    }
    
    // Treatment Plan Progress
    if (session.getTreatmentPlanId() != null) {
        TreatmentPlan plan = treatmentPlanRepository
            .findByIdWithLock(session.getTreatmentPlanId())
            .orElseThrow();
        plan.setCompletedSessions(plan.getCompletedSessions() + 1);
        if (plan.getCompletedSessions() >= plan.getPrescribedSessions()) {
            plan.setStatus(TreatmentPlanStatus.COMPLETED);
        }
        treatmentPlanRepository.save(plan);
    }
    
    return SessionCompletionResult.builder()
        .session(sessionRepository.save(session))
        .billingOutcome(billingOutcome)
        .build();
}
```

### 4.7 Invoice Generation (Per Session)
```java
private BillingOutcome generateInvoiceForSession(TreatmentSession session) {
    Appointment appt = appointmentRepository.findById(session.getAppointmentId()).orElseThrow();
    Service service = serviceRepository.findById(appt.getServiceId()).orElseThrow();
    
    BigDecimal serviceAmount = service.getBaseRate();
    BigDecimal travelCharge = appt.getTravelCharge(); // 0 for clinic
    BigDecimal consumablesAmount = BigDecimal.ZERO; // TODO: consumables module
    
    Invoice invoice = Invoice.builder()
        .invoiceNo(invoiceNumberGenerator.generateNext())
        .patientId(session.getPatientId())
        .appointmentId(session.getAppointmentId())
        .treatmentSessionId(session.getId())
        .billingModel(BillingModel.BILL_PER_SESSION)
        .serviceAmount(serviceAmount)
        .travelCharge(travelCharge)
        .consumablesAmount(consumablesAmount)
        .taxPercentage(settings.getTaxPercentage())
        .invoiceDate(LocalDate.now())
        .build();
    
    invoice.calculateTotals(); // service + travel + consumables - discount + tax
    invoiceRepository.save(invoice);
    
    session.setPaymentStatus(PaymentStatus.UNPAID);
    
    return BillingOutcome.invoiceGenerated(invoice);
}
```

---

## 5. Clinical Documentation Standards

### 5.1 SOAP Note Structure (Guidance for Therapists)
| Section | Field | Requirement |
| :--- | :--- | :--- |
| **Subjective** | `subjectiveNotes` | Patient's reported symptoms, changes since last session |
| **Objective** | `objectiveFindings` | Measurable: ROM, MMT, palpation, special tests |
| **Assessment** | `clinicalNotes` | Clinical reasoning, progress analysis |
| **Plan** | `nextSessionPlan` + `homeAdviceGiven` | Next session goals, home exercise program |

### 5.2 Pain Body Areas (Standardized Codes)
```json
[
  "cervical", "thoracic", "lumbar", "sacral",
  "shoulder_left", "shoulder_right",
  "elbow_left", "elbow_right",
  "wrist_left", "wrist_right",
  "hand_left", "hand_right",
  "hip_left", "hip_right",
  "knee_left", "knee_right",
  "ankle_left", "ankle_right",
  "foot_left", "foot_right",
  "general"
]
```

### 5.3 Modalities Coding (Standardized)
| Code | Full Name | Category |
| :--- | :--- | :--- |
| `IFT` | Interferential Therapy | Electrotherapy |
| `TENS` | Transcutaneous Electrical Nerve Stimulation | Electrotherapy |
| `ULTRASOUND` | Therapeutic Ultrasound | Electrotherapy |
| `DRY_NEEDLING` | Dry Needling | Manual/Invasive |
| `TRACTION` | Mechanical Traction | Mechanical |
| `MANUAL_THERAPY` | Manual Therapy (Mobilization/Manipulation) | Manual |
| `HOT_PACK` | Hot Pack / Moist Heat | Thermal |
| `COLD_PACK` | Cold Pack / Cryotherapy | Thermal |
| `PARAFFIN_WAX` | Paraffin Wax Bath | Thermal |
| `CONTRAST_BATH` | Contrast Bath | Thermal |
| `CPM` | Continuous Passive Motion | Mechanical |
| `BIOFEEDBACK` | EMG Biofeedback | Electrotherapy |

---

## 6. Frontend Components (React)

### 6.1 Session Workspace (`/sessions/{id}`)
- **Three-Pane Layout:**
  1. **Left:** Patient Context (demographics, active plan, package balance, last 3 sessions VAS trend)
  2. **Center:** Clinical Editor (SOAP tabs, VAS slider, modality multi-select, exercise log)
  3. **Right:** Billing Panel (read-only: billing type, package status, invoice preview)

### 6.2 VAS Pain Slider Component
```tsx
<VasSlider 
  value={currentPainVas} 
  onChange={setCurrentPainVas}
  previousValue={previousPainVas}
  showTrend={true}
  required={true}
/>
```
- Visual 0-10 scale with color gradient (Green → Red)
- Shows previous session value as reference marker
- Trend sparkline (last 5 sessions)

### 6.3 Modality Selector
```tsx
<ModalityMultiSelect
  value={modalitiesUsed}
  onChange={setModalitiesUsed}
  allowedModalities={masterList}
  required={settings.enableModalitiesRequired}
  categorized={true} // Group by Electrotherapy, Manual, Thermal, Mechanical
/>
```

### 6.4 Completion Confirmation Modal
- **Validates:** All required fields filled
- **Shows:** Billing outcome preview (Package deduction vs Invoice amount)
- **Confirms:** "This session will be immutable after completion"
- **Actions:** "Save as Draft" | "Complete Session"

---

## 7. Search & Filtering

```
GET /api/v1/treatment-sessions?
  page=0&size=20&
  sort=sessionDate,desc&
  patientId=123&
  therapistId=5&
  treatmentPlanId=8&
  status=COMPLETED,DRAFT&
  billingType=PACKAGE_DEDUCTION&
  dateFrom=2026-11-01&dateTo=2026-12-31&
  painVasMin=5&painVasMax=10
```

---

## 8. Integration Events

| Event | Payload | Consumers |
| :--- | :--- | :--- |
| `TreatmentSessionCompletedEvent` | `sessionId, patientId, therapistId, billingType, packageDeducted?, invoiceId?` | BillingService (if per-session), NotificationService, Analytics |
| `TreatmentSessionDraftSavedEvent` | `sessionId, therapistId` | Auto-save recovery, Collaborative editing (future) |
| `PainScoreRecordedEvent` | `patientId, sessionId, vasScore, bodyAreas` | OutcomesAnalytics, TrendAlerts |

---

## 9. Data Migration Notes

| Laravel Pattern | Spring Boot Implementation |
| :--- | :--- |
| `TreatmentSession::with('patient', 'therapist', 'treatmentPlan')` | `@EntityGraph` or DTO projection |
| `$session->modalities_used` (JSON cast) | `@JdbcTypeCode(SqlTypes.JSON)` List<String> |
| `$session->payment_status` enum | `@Enumerated(EnumType.STRING)` |
| `billing_type` logic in controller | Domain service `BillingDeterminationService` |

---

## 10. Audit & Compliance

### 10.1 Immutable Session Audit
```sql
CREATE TABLE treatment_session_audit (
    id BIGSERIAL PRIMARY KEY,
    session_id BIGINT NOT NULL,
    version INT NOT NULL,
    snapshot JSONB NOT NULL,  -- Full session JSON at completion
    completed_by BIGINT NOT NULL,
    completed_at TIMESTAMP NOT NULL,
    amended_by BIGINT,        -- Null if original
    amended_at TIMESTAMP,     -- Null if original
    amendment_reason TEXT
);
```

### 10.2 Amendment Workflow (Admin Only)
1. Admin requests amendment → creates `AMENDED` version
2. Original session marked `SUPERSEDED`
3. New version linked via `supersedes_session_id`
4. Full audit trail preserved
5. Billing recalculation if clinical changes affect billing
