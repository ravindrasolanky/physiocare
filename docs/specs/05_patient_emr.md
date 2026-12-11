# PhysioCare - Patient EMR (Electronic Medical Records) Module Specification

> **Target Platform:** Spring Boot 4.x (Java 21+) + React 19 with TypeScript strict mode and Vite (Function components only)  
> **Source Platform:** Laravel 13.x (PHP 8.3)  
> **Database:** MySQL 8.0 / PostgreSQL 16 / Oracle 21c (Dialect-agnostic JPA + JPQL)  
> **Source Reference:** Laravel `Patient` Model, `PatientsController`, Blade Views (`patients/index`, `create`, `edit`, `show`)  
> **Core Entity:** `patients` table + related clinical entities

---

## 1. Module Overview

The Patient EMR module is the clinical backbone of PhysioCare. It manages patient demographics, medical history, clinical assessments, treatment plans, and serves as the central hub linking all clinical and financial sub-modules.

### Key Responsibilities:
- Patient registration & demographic management
- Medical/Surgical/Allergy history capture
- Clinical assessment workflow (Subjective/Objective/Assessment/Plan)
- Longitudinal treatment plan tracking
- Cross-module reference for appointments, sessions, billing, exercises

---

## 2. API Endpoints

### 2.1 Patient Demographics (CRUD)

| Method | Endpoint | Description | Roles | Response DTO |
| :--- | :--- | :--- | :--- | :--- |
| `GET` | `/api/v1/patients` | Paginated, filterable patient list | ADMIN, THERAPIST, RECEPTIONIST | `Page<PatientListDTO>` |
| `GET` | `/api/v1/patients/search` | Autocomplete search (name, phone, UID) | ADMIN, THERAPIST, RECEPTIONIST | `List<PatientSearchDTO>` |
| `GET` | `/api/v1/patients/{id}` | Full demographic + clinical summary | ADMIN, THERAPIST, RECEPTIONIST | `PatientDetailDTO` |
| `POST` | `/api/v1/patients` | Register new patient | ADMIN, RECEPTIONIST | `PatientDetailDTO` |
| `PUT` | `/api/v1/patients/{id}` | Update demographics | ADMIN, RECEPTIONIST | `PatientDetailDTO` |
| `PATCH` | `/api/v1/patients/{id}/status` | Change status (active/discharged/inactive) | ADMIN | `PatientDetailDTO` |
| `DELETE` | `/api/v1/patients/{id}` | Soft delete (archive) | ADMIN | `204 No Content` |

### 2.2 Clinical Data Access (Role-Filtered)

| Method | Endpoint | Description | Roles | Response DTO |
| :--- | :--- | :--- | :--- | :--- |
| `GET` | `/api/v1/patients/{id}/clinical` | Clinical timeline: assessments, plans, sessions | ADMIN, THERAPIST | `PatientClinicalDTO` |
| `GET` | `/api/v1/patients/{id}/financial` | Financial timeline: invoices, payments, packages | ADMIN, RECEPTIONIST, ACCOUNTANT | `PatientFinancialDTO` |
| `GET` | `/api/v1/patients/{id}/exercises` | Prescribed exercises (active/history) | ADMIN, THERAPIST | `List<PrescribedExerciseDTO>` |
| `GET` | `/api/v1/patients/{id}/appointments` | Upcoming & past appointments | ADMIN, THERAPIST, RECEPTIONIST | `List<AppointmentDTO>` |

---

## 3. Data Transfer Objects (DTOs)

### 3.1 PatientListDTO (List View - Minimal)
```json
{
  "id": 123,
  "patientUid": "PHY-2026-0042",
  "fullName": "Rajesh Kumar",
  "age": 45,
  "gender": "MALE",
  "phone": "+91-9876512340",
  "status": "ACTIVE",
  "createdAt": "2026-01-15T10:30:00Z",
  "lastVisitAt": "2026-12-08T14:20:00Z",
  "activePackage": {
    "remainingSessions": 3,
    "expiryDate": "2027-01-15"
  }
}
```

### 3.2 PatientDetailDTO (Demographics Full)
```json
{
  "id": 123,
  "patientUid": "PHY-2026-0042",
  "firstName": "Rajesh",
  "lastName": "Kumar",
  "gender": "MALE",
  "dateOfBirth": "1981-03-22",
  "age": 45,
  "bloodGroup": "B+",
  "phone": "+91-9876512340",
  "email": "rajesh.kumar@email.com",
  "address": "123 MG Road, Bangalore - 560001",
  "latitude": 12.9716,
  "longitude": 77.5946,
  "emergencyContact": {
    "name": "Sunita Kumar",
    "phone": "+91-9876512341",
    "relation": "Spouse"
  },
  "medicalHistory": "Type 2 Diabetes (controlled), Hypertension",
  "surgicalHistory": "Appendectomy 2010",
  "allergies": "Penicillin, Latex",
  "status": "ACTIVE",
  "createdAt": "2026-01-15T10:30:00Z",
  "updatedAt": "2026-12-08T14:20:00Z"
}
```

### 3.3 PatientClinicalDTO (Clinical Timeline - Therapist View)
```json
{
  "patient": { ...PatientDetailDTO... },
  "assessments": [
    {
      "id": 10,
      "assessmentDate": "2026-11-01",
      "chiefComplaint": "Low back pain radiating to left leg",
      "painScaleVas": 7,
      "painBodyAreas": ["lumbar", "hip_left"],
      "provisionalDiagnosis": "L4-L5 Disc Herniation with Left Radiculopathy",
      "recommendedSessionsCount": 12,
      "therapistName": "Dr. Priya Sharma"
    }
  ],
  "treatmentPlans": [
    {
      "id": 5,
      "diagnosis": "L4-L5 Disc Herniation",
      "goals": "Reduce radicular pain to VAS ≤2, restore full lumbar ROM",
      "prescribedSessions": 12,
      "completedSessions": 4,
      "frequencyPerWeek": 3,
      "status": "ACTIVE",
      "startDate": "2026-11-01",
      "estimatedEndDate": "2027-01-15"
    }
  ],
  "recentSessions": [
    {
      "id": 28,
      "sessionNumber": 4,
      "sessionDate": "2026-12-08",
      "modalitiesUsed": ["IFT", "Traction", "Manual Therapy"],
      "currentPainVas": 4,
      "billingType": "PACKAGE_DEDUCTION"
    }
  ],
  "activePrescriptions": [
    {
      "exerciseName": "Cat-Camel Mobilization",
      "sets": 3,
      "repetitions": 10,
      "frequencyTimesDaily": 2,
      "status": "ACTIVE"
    }
  ]
}
```

### 3.4 PatientFinancialDTO (Financial Timeline - Receptionist/Accountant View)
```json
{
  "patient": { ...PatientDetailDTO... },
  "summary": {
    "totalInvoiced": 45000.00,
    "totalPaid": 38000.00,
    "balanceDue": 7000.00,
    "activePackages": 1,
    "exhaustedPackages": 2
  },
  "invoices": [
    {
      "id": 56,
      "invoiceNo": "INV-20261208-001",
      "invoiceDate": "2026-12-08",
      "billingModel": "PACKAGE_UPFRONT",
      "totalAmount": 12000.00,
      "paidAmount": 12000.00,
      "balanceAmount": 0.00,
      "paymentStatus": "PAID"
    }
  ],
  "payments": [
    {
      "id": 42,
      "paymentNo": "PAY-20261208-005",
      "paymentDate": "2026-12-08T14:30:00Z",
      "amount": 12000.00,
      "paymentMethod": "UPI",
      "invoiceNo": "INV-20261208-001"
    }
  ],
  "patientPackages": [
    {
      "id": 8,
      "packageName": "12 Session Package",
      "totalSessions": 12,
      "usedSessions": 4,
      "remainingSessions": 8,
      "status": "ACTIVE",
      "expiryDate": "2027-01-15",
      "purchaseDate": "2026-11-15"
    }
  ]
}
```

### 3.5 Create/Update Request DTOs
```json
POST /api/v1/patients
PUT /api/v1/patients/{id}

{
  "firstName": "Rajesh",           // Required, 1-100 chars
  "lastName": "Kumar",             // Optional, 1-100 chars
  "gender": "MALE",                // Required: MALE, FEMALE, OTHER
  "dateOfBirth": "1981-03-22",     // Required, past date
  "bloodGroup": "B+",              // Optional, regex: ^(A|B|AB|O)[+-]$
  "phone": "+91-9876512340",       // Required, unique, E.164 format
  "email": "rajesh@email.com",     // Optional, unique, valid email
  "address": "123 MG Road...",     // Optional
  "latitude": 12.9716,             // Optional, -90 to 90
  "longitude": 77.5946,            // Optional, -180 to 180
  "emergencyContactName": "Sunita Kumar",
  "emergencyContactPhone": "+91-9876512341",
  "emergencyContactRelation": "Spouse",
  "medicalHistory": "Diabetes...",  // Optional
  "surgicalHistory": "Appendectomy", // Optional
  "allergies": "Penicillin",        // Optional
  "status": "ACTIVE"               // Optional on create (default ACTIVE)
}
```

---

## 4. Business Rules & Validation

### 4.1 Patient UID Generation (`PHY-YYYY-NNNN`)
```java
@Service
@RequiredArgsConstructor
public class PatientUidGenerator {
    private final PatientRepository patientRepository;
    
    @Transactional
    public String generateNextUid() {
        int year = Year.now().getValue();
        long count = patientRepository.countByPatientUidStartingWith("PHY-" + year + "-");
        return String.format("PHY-%d-%04d", year, count + 1);
    }
}
```
- **Uniqueness:** Database UNIQUE constraint + application-level check
- **Concurrency:** `@Transactional` + `SELECT ... FOR UPDATE` on counting query

### 4.2 Age Auto-Calculation
- `age` is **stored** at registration (not computed on fly)
- Updated only via admin correction or annual batch job
- Formula: `floor(DATEDIFF(CURRENT_DATE, dob) / 365.25)`

### 4.3 Duplicate Detection (Registration)
| Check | Fields | Action |
| :--- | :--- | :--- |
| **Exact Phone Match** | `phone` | Block + show existing patient |
| **Phone + Name Fuzzy** | `phone` + `firstName` + `lastName` | Warn + allow override |
| **Email Match** | `email` | Warn (email not unique in source) |

### 4.4 Status Transitions
```
ACTIVE → DISCHARGED: Treatment complete, no future appointments
ACTIVE → INACTIVE: No visit > 180 days (manual or batch)
DISCHARGED → ACTIVE: New complaint, re-registration
INACTIVE → ACTIVE: Patient returns
```
- **Constraint:** Cannot delete if linked sessions/invoices exist (Soft delete only)

### 4.5 GPS Coordinates Validation
- Required for Home Visit eligibility
- Range: `latitude` [-90, 90], `longitude` [-180, 180]
- Used for: Travel distance calculation, therapist routing

---

## 5. Search & Filtering (List Endpoint)

### 5.1 Query Parameters
```
GET /api/v1/patients?
  page=0&size=20&
  sort=createdAt,desc&
  search=rajesh&
  status=ACTIVE&
  hasActivePackage=true&
  therapistId=5&
  dateFrom=2026-01-01&
  dateTo=2026-12-31
```

| Parameter | Type | Description |
| :--- | :--- | :--- |
| `search` | string | Searches: patientUid, firstName, lastName, phone, email |
| `status` | enum | ACTIVE, DISCHARGED, INACTIVE |
| `hasActivePackage` | boolean | Filter patients with active package balance > 0 |
| `therapistId` | long | Patients with appointments assigned to therapist |
| `dateFrom/dateTo` | date | Registration date range |

### 5.2 Sorting Options
| Field | Default Direction |
| :--- | :--- |
| `createdAt` | DESC |
| `patientUid` | ASC |
| `firstName` | ASC |
| `lastVisitAt` | DESC |
| `balanceDue` | DESC (financial view only) |

---

## 6. Frontend Components (React)

### 6.1 Patient List Page (`/patients`)
- **Table Columns:** UID, Name, Age/Gender, Phone, Status, Active Package, Last Visit, Actions
- **Inline Actions:** View, Edit, New Appointment, New Session (if therapist)
- **Bulk Actions:** Export CSV, Status Change (Admin)
- **Real-time Search:** Debounced 300ms autocomplete

### 6.2 Patient Form (`/patients/new`, `/patients/{id}/edit`)
- **Tabs:** Demographics, Medical History, Emergency Contact, Location
- **Validation:** Client-side (Zod/Yup) matching server rules
- **Phone Uniqueness Check:** Async blur validation

### 6.3 Patient Detail (`/patients/{id}`)
- **Tabbed Layout:**
  1. **Overview:** Demographics + Quick Stats (balance, package, next appt)
  2. **Clinical:** Assessments, Treatment Plans, Sessions timeline
  3. **Financial:** Invoices, Payments, Packages
  4. **Exercises:** Current prescriptions with adherence tracking
  5. **Appointments:** Calendar view + list

---

## 7. Integration Events (Domain Events)

> Published via Spring `ApplicationEventPublisher` for cross-module sync

| Event | Payload | Consumers |
| :--- | :--- | :--- |
| `PatientRegisteredEvent` | `patientId, patientUid, therapistId?` | NotificationService (welcome SMS), AppointmentService (prefill) |
| `PatientStatusChangedEvent` | `patientId, oldStatus, newStatus` | BillingService (stop recurring), ScheduleService (cancel future) |
| `PatientMergedEvent` | `survivorId, mergedId` | All modules (reassign FKs) |

---

## 8. Data Migration Notes (Laravel → Spring Boot)

| Laravel Pattern | Spring Boot Implementation |
| :--- | :--- |
| `Patient::with(['packages', 'invoices'])` | `@EntityGraph(attributePaths = {"patientPackages.package", "invoices"})` |
| `$patient->getRemainingSessionsAttribute()` | `@Transient` getter in entity or DTO projection |
| `$patient->age` (accessor) | Stored column + `@PrePersist`/`@PreUpdate` calculation |
| Soft Deletes (`deleted_at`) | `status` enum (no soft delete) or separate `archived_at` column |

---

## 9. Audit Requirements

All demographic changes MUST create audit log:
```sql
CREATE TABLE patient_audit_log (
    id BIGSERIAL PRIMARY KEY,
    patient_id BIGINT NOT NULL,
    changed_by BIGINT NOT NULL,
    field_name VARCHAR(100) NOT NULL,
    old_value TEXT,
    new_value TEXT,
    changed_at TIMESTAMP DEFAULT NOW()
);
```
Fields audited: `phone`, `email`, `address`, `status`, `medical_history`, `surgical_history`, `allergies`, `emergency_contact_*`
