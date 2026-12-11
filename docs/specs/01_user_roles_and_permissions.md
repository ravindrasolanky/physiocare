# PhysioCare - User Roles & Permission Matrix Specification

> **Target Platform:** Spring Boot 4.x (Java 21+) + React 19 with TypeScript strict mode and Vite (Function components only)  
> **Source Platform:** Laravel 13.x (PHP 8.3)  
> **Security Model:** JWT Stateless Authentication + Spring Security 7 Method-Level Security  
> **Source Reference:** Laravel Gates/Policies + Middleware (`role:admin,therapist`, `role:admin,receptionist`)

---

## 1. Role Taxonomy

| Role Code | Display Name | Description | Laravel Source Role Enum |
| :--- | :--- | :--- | :--- |
| `ADMIN` | System Administrator | Full platform access: user management, financial oversight, clinical configuration, system settings. | `admin` |
| `THERAPIST` | Physiotherapist | Clinical operations: patient assessments, treatment sessions, exercise prescriptions, home visits. **Zero financial data access.** | `therapist` |
| `RECEPTIONIST` | Front Desk Coordinator | Patient intake, appointment scheduling, queue management, invoice generation, payment collection, package sales. **No clinical assessment editing.** | `receptionist` |
| `ACCOUNTANT` | Finance Officer | Read-only financial reporting, invoice audit trails, payment reconciliation, tax summaries. | `accountant` |
| `PATIENT` | Patient Portal (Future) | Self-service: view upcoming appointments, prescribed exercises, download invoices/receipts. | `patient` |

---

## 2. Permission Matrix (RBAC)

### Legend:
- **✅ Full Access** – Create, Read, Update, Delete (CRUD)
- **👁 Read Only** – List + Detail view only
- **✏️ Write Limited** – Create/Update specific fields only
- **🚫 Denied** – No access (403 Forbidden)
- **🔐 Owned Only** – Access restricted to records owned by/assigned to the authenticated user

| Domain / Resource | ADMIN | THERAPIST | RECEPTIONIST | ACCOUNTANT | PATIENT |
| :--- | :---: | :---: | :---: | :---: | :---: |
| **User Management** | | | | | |
| `users` (CRUD) | ✅ | 🚫 | 🚫 | 🚫 | 🚫 |
| `users` (Role Assignment) | ✅ | 🚫 | 🚫 | 🚫 | 🚫 |
| `therapist_profiles` (CRUD) | ✅ | 🔐 Own Profile | 🚫 | 🚫 | 🚫 |
| **Patient EMR** | | | | | |
| `patients` (Create) | ✅ | 🚫 | ✅ | 🚫 | 🚫 |
| `patients` (Read - Demographics) | ✅ | ✅ | ✅ | 👁 | 🔐 Own |
| `patients` (Read - Clinical Notes) | ✅ | ✅ | 🚫 | 🚫 | 🔐 Own |
| `patients` (Update - Demographics) | ✅ | 🚫 | ✏️ Limited | 🚫 | 🔐 Own Limited |
| `patients` (Update - Clinical) | ✅ | ✅ | 🚫 | 🚫 | 🚫 |
| `patients` (Delete/Archive) | ✅ | 🚫 | 🚫 | 🚫 | 🚫 |
| **Appointments & Scheduling** | | | | | |
| `appointments` (Create - Clinic) | ✅ | 🚫 | ✅ | 🚫 | 🚫 |
| `appointments` (Create - Home Visit) | ✅ | ✅ | ✅ | 🚫 | 🚫 |
| `appointments` (Read All) | ✅ | 🔐 Assigned | ✅ | 👁 | 🔐 Own |
| `appointments` (Update Status) | ✅ | ✅ (check_in → in_progress → completed) | ✅ (scheduled → checked_in) | 🚫 | 🚫 |
| `appointments` (Cancel/No-Show) | ✅ | ✅ | ✅ | 🚫 | 🚫 |
| `appointments` (Token Queue Mgmt) | ✅ | 👁 | ✅ | 🚫 | 🚫 |
| `appointments` (Therapist Assignment) | ✅ | 🚫 | ✅ | 🚫 | 🚫 |
| **Clinical Assessments & Plans** | | | | | |
| `assessments` (CRUD) | ✅ | ✅ | 🚫 | 🚫 | 👁 Own |
| `treatment_plans` (CRUD) | ✅ | ✅ | 🚫 | 🚫 | 👁 Own |
| `treatment_plans` (Milestone Updates) | ✅ | ✅ | 🚫 | 🚫 | 🚫 |
| **Treatment Sessions** | | | | | |
| `treatment_sessions` (Create/Start) | ✅ | ✅ | 🚫 | 🚫 | 🚫 |
| `treatment_sessions` (Clinical Notes) | ✅ | ✅ | 🚫 | 🚫 | 👁 Own |
| `treatment_sessions` (VAS Pain Entry) | ✅ | ✅ | 🚫 | 🚫 | 👁 Own |
| `treatment_sessions` (Modalities JSON) | ✅ | ✅ | 🚫 | 🚫 | 👁 Own |
| `treatment_sessions` (Billing Type Selection) | ✅ | ✅ | 🚫 | 🚫 | 🚫 |
| `treatment_sessions` (Complete/Finalize) | ✅ | ✅ | 🚫 | 🚫 | 🚫 |
| **Billing & Invoicing** | | | | | |
| `services` (Rate Config) | ✅ | 🚫 | 🚫 | 🚫 | 🚫 |
| `packages` (Bundle Config) | ✅ | 🚫 | 🚫 | 🚫 | 🚫 |
| `invoices` (Generate - Per Session) | ✅ | 🚫 | ✅ | 🚫 | 🚫 |
| `invoices` (Generate - Package Sale) | ✅ | 🚫 | ✅ | 🚫 | 🚫 |
| `invoices` (Read All) | ✅ | 🚫 | ✅ | ✅ | 🔐 Own |
| `invoices` (Read Financial Totals) | ✅ | 🚫 | ✅ | ✅ | 🔐 Own |
| `invoices` (Void/Adjust) | ✅ | 🚫 | 🚫 | 🚫 | 🚫 |
| `payments` (Record Collection) | ✅ | 🚫 | ✅ | 🚫 | 🚫 |
| `payments` (Refund/Reversal) | ✅ | 🚫 | 🚫 | 🚫 | 🚫 |
| `patient_packages` (Sell/Activate) | ✅ | 🚫 | ✅ | 🚫 | 🚫 |
| `patient_packages` (Session Deduction - Auto) | ✅ | ✅ (via session completion) | 🚫 | 🚫 | 🚫 |
| `patient_packages` (Read Balance) | ✅ | 🚫 | ✅ | ✅ | 🔐 Own |
| **Exercise Library & Prescription** | | | | | |
| `exercises` (Library CRUD) | ✅ | ✅ | 🚫 | 🚫 | 🚫 |
| `prescribed_exercises` (Create) | ✅ | ✅ | 🚫 | 🚫 | 🚫 |
| `prescribed_exercises` (Read) | ✅ | ✅ | 🚫 | 👁 | 🔐 Own |
| **Equipment Management** | | | | | |
| `equipment` (CRUD) | ✅ | 👁 | 🚫 | 🚫 | 🚫 |
| `equipment` (Assign to Home Visit) | ✅ | ✅ | 🚫 | 🚫 | 🚫 |
| **Reports & Analytics** | | | | | |
| `dashboard` (Revenue KPIs) | ✅ | 🚫 | 👁 (Desk Only) | ✅ | 🚫 |
| `dashboard` (Therapist Workload) | ✅ | 🔐 Own | 🚫 | 🚫 | 🚫 |
| `dashboard` (Patient Census) | ✅ | ✅ | ✅ | 🚫 | 🚫 |
| `reports` (Financial Export) | ✅ | 🚫 | 🚫 | ✅ | 🚫 |
| `reports` (Clinical Outcomes) | ✅ | ✅ | 🚫 | 🚫 | 🚫 |
| **System Settings** | | | | | |
| `settings` (Global Config) | ✅ | 🚫 | 🚫 | 🚫 | 🚫 |
| `settings` (Clinic Info) | ✅ | 🚫 | 👁 | 🚫 | 🚫 |

---

## 3. Spring Security Implementation Mapping

### 3.1 Authority Naming Convention
```
ROLE_ADMIN
ROLE_THERAPIST
ROLE_RECEPTIONIST
ROLE_ACCOUNTANT
ROLE_PATIENT
```

### 3.2 Method-Level Security Annotations (Spring Boot)

```java
// User Management
@PreAuthorize("hasRole('ADMIN')")
public User createUser(UserDTO dto);

// Patient Demographics - Receptionist can create
@PreAuthorize("hasAnyRole('ADMIN', 'RECEPTIONIST')")
public Patient createPatient(PatientDTO dto);

// Clinical Read - Therapist + Admin
@PreAuthorize("hasAnyRole('ADMIN', 'THERAPIST')")
public PatientClinicalView getClinicalRecord(Long patientId);

// Financial Read - Admin, Receptionist, Accountant ONLY
@PreAuthorize("hasAnyRole('ADMIN', 'RECEPTIONIST', 'ACCOUNTANT')")
public InvoiceFinancialView getInvoiceFinancials(Long invoiceId);

// Session Completion - Therapist triggers package deduction
@PreAuthorize("hasAnyRole('ADMIN', 'THERAPIST')")
public TreatmentSession completeSession(Long sessionId, SessionCompletionDTO dto);

// Package Deduction (Internal - called by session completion)
@Transactional
@Lock(LockModeType.PESSIMISTIC_WRITE)
public PatientPackage deductSession(Long patientPackageId);
```

### 3.3 DTO Projection Strategy (Data Masking)

| DTO Class | Exposed To | Fields Included |
| :--- | :--- | :--- |
| `PatientPublicDTO` | All Roles | id, patientUid, firstName, lastName, phone, status |
| `PatientClinicalDTO` | ADMIN, THERAPIST, PATIENT (own) | + medicalHistory, surgicalHistory, allergies, assessments, treatmentPlans |
| `PatientFinancialDTO` | ADMIN, RECEPTIONIST, ACCOUNTANT | + invoices[], payments[], patientPackages[], balanceDue |
| `InvoiceFullDTO` | ADMIN, RECEPTIONIST, ACCOUNTANT | All financial fields |
| `InvoicePatientDTO` | PATIENT (own) | invoiceNo, date, totalAmount, balanceAmount, paymentStatus (no per-unit rates) |

---

## 4. JWT Token Claims Structure

```json
{
  "sub": "user_id",
  "email": "therapist@clinic.com",
  "roles": ["THERAPIST"],
  "permissions": [
    "patient:read:clinical",
    "session:create",
    "session:complete",
    "exercise:prescribe"
  ],
  "therapistProfileId": 12,
  "iat": 1702200000,
  "exp": 1702286400
}
```

- **Access Token TTL:** 15 minutes (configurable)
- **Refresh Token TTL:** 7 days (rotating)
- **Token Storage:** HttpOnly Secure Cookie (frontend) + Authorization Header (API)

---

## 5. API Endpoint Authorization Matrix (Summary)

| HTTP Method | Endpoint Pattern | Required Role(s) |
| :--- | :--- | :--- |
| `POST` | `/api/v1/patients` | ADMIN, RECEPTIONIST |
| `GET` | `/api/v1/patients/{id}/clinical` | ADMIN, THERAPIST |
| `GET` | `/api/v1/patients/{id}/financial` | ADMIN, RECEPTIONIST, ACCOUNTANT |
| `POST` | `/api/v1/appointments` | ADMIN, RECEPTIONIST, THERAPIST (home visit only) |
| `PATCH` | `/api/v1/appointments/{id}/status` | ADMIN, THERAPIST (clinical), RECEPTIONIST (front-desk) |
| `POST` | `/api/v1/treatment-sessions` | ADMIN, THERAPIST |
| `PATCH` | `/api/v1/treatment-sessions/{id}/complete` | ADMIN, THERAPIST |
| `POST` | `/api/v1/invoices` | ADMIN, RECEPTIONIST |
| `GET` | `/api/v1/invoices` | ADMIN, RECEPTIONIST, ACCOUNTANT |
| `POST` | `/api/v1/payments` | ADMIN, RECEPTIONIST |
| `POST` | `/api/v1/patient-packages` | ADMIN, RECEPTIONIST |
| `GET` | `/api/v1/exercises` | ADMIN, THERAPIST |
| `POST` | `/api/v1/prescribed-exercises` | ADMIN, THERAPIST |
| `GET` | `/api/v1/reports/financial` | ADMIN, ACCOUNTANT |
| `GET` | `/api/v1/dashboard/therapist` | ADMIN, THERAPIST (own) |

---

## 6. Frontend Route Guards (React Router)

```typescript
// Route Protection Mapping
const routePermissions = {
  '/admin/**': ['ADMIN'],
  '/therapist/**': ['ADMIN', 'THERAPIST'],
  '/reception/**': ['ADMIN', 'RECEPTIONIST'],
  '/accounting/**': ['ADMIN', 'ACCOUNTANT'],
  '/patient/**': ['ADMIN', 'THERAPIST', 'RECEPTIONIST', 'PATIENT'],
  '/exercises/library': ['ADMIN', 'THERAPIST'],
  '/billing/**': ['ADMIN', 'RECEPTIONIST', 'ACCOUNTANT'],
};

// Component-Level Feature Flags
const featureFlags = {
  showFinancialTotals: (roles) => roles.includes('ADMIN') || roles.includes('RECEPTIONIST') || roles.includes('ACCOUNTANT'),
  showClinicalNotes: (roles) => roles.includes('ADMIN') || roles.includes('THERAPIST'),
  canPrescribeExercises: (roles) => roles.includes('ADMIN') || roles.includes('THERAPIST'),
  canManagePackages: (roles) => roles.includes('ADMIN') || roles.includes('RECEPTIONIST'),
};
```
