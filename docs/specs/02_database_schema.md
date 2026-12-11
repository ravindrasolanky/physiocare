# PhysioCare - Database Schema & Entity Relationship Specification

> **Target Platform:** Spring Boot 4.x (Java 21+) + React 19 with TypeScript strict mode and Vite (Function components only)  
> **Source Platform:** Laravel 13.x (PHP 8.3)  
> **Database:** MySQL 8.0 / PostgreSQL 16 / Oracle 21c (Dialect-agnostic JPA + JPQL)  
> **Source Reference:** Laravel 13.x Migrations (18 migration files)  
> **Naming Conventions:** snake_case tables, snake_case columns, explicit FK names, UUID not used (BigInt PKs)  
> **Runtime:** Spring Boot 4.x, Java 21+, Spring Security 7, Jackson 3

---

## 1. Entity Relationship Diagram (Textual)

```
┌─────────────┐       ┌──────────────────┐       ┌─────────────┐
│   users     │◄──────│ therapist_profiles│       │  services   │
└──────┬──────┘       └──────────────────┘       └──────┬──────┘
       │ 1                                            1 │
       │                                                │
       ▼                                                ▼
┌─────────────┐       ┌─────────────┐       ┌─────────────────┐
│ appointments│◄──────│  patients   │──────►│ patient_packages│
└──────┬──────┘       └──────┬──────┘       └────────┬────────┘
       │ 1                  │ 1                      │ 1
       │                    │                        │
       ▼                    ▼                        ▼
┌─────────────────┐  ┌─────────────┐         ┌────────────┐
│treatment_sessions│  │ assessments │         │  packages  │
└────────┬────────┘  └─────────────┘         └────────────┘
         │ 1
         │
         ▼
┌─────────────────┐       ┌─────────────┐
│    invoices     │◄──────│  payments   │
└─────────────────┘       └─────────────┘

┌─────────────┐       ┌─────────────────────┐
│  exercises  │◄──────│ prescribed_exercises│
└─────────────┘       └─────────────────────┘
                              ▲
                              │
                      ┌───────┴───────┐
                      │ treatment_plans│
                      └───────────────┘

┌─────────────┐
│  equipment  │
└─────────────┘
```

---

## 2. Core Tables - Detailed Schema

### 2.1 `users` (Authentication & Staff)

| Column | Type | Constraints | Description |
| :--- | :--- | :--- | :--- |
| `id` | BIGINT UNSIGNED | PK, Auto Increment | Internal surrogate key |
| `name` | VARCHAR(255) | NOT NULL | Full display name |
| `email` | VARCHAR(255) | UNIQUE, NOT NULL | Login identifier |
| `phone` | VARCHAR(20) | NULLABLE | Contact number |
| `password` | VARCHAR(255) | NOT NULL | Bcrypt/Argon2 hash |
| `role` | ENUM | NOT NULL, DEFAULT 'receptionist' | `admin`, `therapist`, `receptionist`, `accountant`, `patient` |
| `status` | ENUM | NOT NULL, DEFAULT 'active' | `active`, `inactive` |
| `email_verified_at` | TIMESTAMP | NULLABLE | Email verification timestamp |
| `remember_token` | VARCHAR(100) | NULLABLE | Laravel remember token |
| `created_at` | TIMESTAMP | NULLABLE | Audit |
| `updated_at` | TIMESTAMP | NULLABLE | Audit |

**Indexes:** `users_email_unique` (UNIQUE), `users_role_index`

---

### 2.2 `therapist_profiles` (Clinical Staff Extension)

| Column | Type | Constraints | Description |
| :--- | :--- | :--- | :--- |
| `id` | BIGINT UNSIGNED | PK, Auto Increment | |
| `user_id` | BIGINT UNSIGNED | FK → `users.id`, UNIQUE, ON DELETE CASCADE | One-to-One |
| `qualification` | VARCHAR(255) | NOT NULL | Degree/Certification |
| `specialization` | VARCHAR(255) | NOT NULL, DEFAULT 'General Physiotherapy' | Clinical focus |
| `license_number` | VARCHAR(100) | NOT NULL | Professional license |
| `experience_years` | SMALLINT UNSIGNED | NOT NULL | Years of practice |
| `slot_duration_minutes` | SMALLINT UNSIGNED | NOT NULL, DEFAULT 45 | Appointment slot size |
| `consultation_fee` | DECIMAL(10,2) | NOT NULL, DEFAULT 500.00 | Clinic session base rate |
| `home_visit_fee` | DECIMAL(10,2) | NOT NULL, DEFAULT 800.00 | Domiciliary base rate |
| `is_available_for_home_visits` | BOOLEAN | NOT NULL, DEFAULT TRUE | Eligibility flag |
| `created_at` | TIMESTAMP | NULLABLE | |
| `updated_at` | TIMESTAMP | NULLABLE | |

**Indexes:** `therapist_profiles_user_id_unique` (UNIQUE)

---

### 2.3 `patients` (Core EMR Entity)

| Column | Type | Constraints | Description |
| :--- | :--- | :--- | :--- |
| `id` | BIGINT UNSIGNED | PK, Auto Increment | |
| `patient_uid` | VARCHAR(20) | UNIQUE, NOT NULL | Format: `PHY-YYYY-NNNN` |
| `first_name` | VARCHAR(100) | NOT NULL | |
| `last_name` | VARCHAR(100) | NULLABLE | |
| `gender` | ENUM | NOT NULL | `male`, `female`, `other` |
| `dob` | DATE | NOT NULL | Date of Birth |
| `age` | TINYINT UNSIGNED | NOT NULL | Computed/Stored at registration |
| `blood_group` | VARCHAR(10) | NULLABLE | A+, B-, O+, etc. |
| `phone` | VARCHAR(20) | NOT NULL | Primary contact |
| `email` | VARCHAR(255) | NULLABLE | |
| `address` | TEXT | NULLABLE | Full residential address |
| `latitude` | DECIMAL(10,8) | NULLABLE | GPS for home visit routing |
| `longitude` | DECIMAL(11,8) | NULLABLE | GPS for home visit routing |
| `emergency_contact_name` | VARCHAR(100) | NULLABLE | |
| `emergency_contact_phone` | VARCHAR(20) | NULLABLE | |
| `emergency_contact_relation` | VARCHAR(50) | NULLABLE | |
| `medical_history` | TEXT | NULLABLE | Chronic conditions, comorbidities |
| `surgical_history` | TEXT | NULLABLE | Past surgeries |
| `allergies` | TEXT | NULLABLE | Drug/latex allergies |
| `status` | ENUM | NOT NULL, DEFAULT 'active' | `active`, `discharged`, `inactive` |
| `created_at` | TIMESTAMP | NULLABLE | |
| `updated_at` | TIMESTAMP | NULLABLE | |

**Indexes:** 
- `patients_patient_uid_unique` (UNIQUE)
- `patients_phone_index`
- `patients_status_index`
- `patients_created_at_index`

---

### 2.4 `services` (Billable Service Catalog)

| Column | Type | Constraints | Description |
| :--- | :--- | :--- | :--- |
| `id` | BIGINT UNSIGNED | PK, Auto Increment | |
| `code` | VARCHAR(50) | UNIQUE, NOT NULL | Internal code (e.g., `PHYSIO_SESSION`) |
| `name` | VARCHAR(255) | NOT NULL | Display name |
| `description` | TEXT | NULLABLE | |
| `service_type` | ENUM | NOT NULL | `clinic_session`, `home_visit_session`, `consultation`, `modality`, `consumable` |
| `base_rate` | DECIMAL(10,2) | NOT NULL | Standard clinic rate |
| `home_visit_additional_fee` | DECIMAL(10,2) | NOT NULL, DEFAULT 0.00 | Extra for domiciliary |
| `is_active` | BOOLEAN | NOT NULL, DEFAULT TRUE | Soft enable/disable |
| `created_at` | TIMESTAMP | NULLABLE | |
| `updated_at` | TIMESTAMP | NULLABLE | |

---

### 2.5 `packages` (Prepaid Bundle Definitions)

| Column | Type | Constraints | Description |
| :--- | :--- | :--- | :--- |
| `id` | BIGINT UNSIGNED | PK, Auto Increment | |
| `name` | VARCHAR(255) | NOT NULL | e.g., "10 Session Package" |
| `description` | TEXT | NULLABLE | |
| `total_sessions` | SMALLINT UNSIGNED | NOT NULL | 10, 20, etc. |
| `price` | DECIMAL(10,2) | NOT NULL | Lump sum price |
| `validity_days` | SMALLINT UNSIGNED | NOT NULL, DEFAULT 60 | Expiry window from activation |
| `is_active` | BOOLEAN | NOT NULL, DEFAULT TRUE | |
| `created_at` | TIMESTAMP | NULLABLE | |
| `updated_at` | TIMESTAMP | NULLABLE | |

---

### 2.6 `patient_packages` (Purchased Package Instances)

| Column | Type | Constraints | Description |
| :--- | :--- | :--- | :--- |
| `id` | BIGINT UNSIGNED | PK, Auto Increment | |
| `patient_id` | BIGINT UNSIGNED | FK → `patients.id`, ON DELETE CASCADE | |
| `package_id` | BIGINT UNSIGNED | FK → `packages.id`, ON DELETE RESTRICT | |
| `purchase_date` | DATE | NOT NULL | Activation date |
| `expiry_date` | DATE | NOT NULL | `purchase_date + validity_days` |
| `total_sessions` | SMALLINT UNSIGNED | NOT NULL | Denormalized from package |
| `used_sessions` | SMALLINT UNSIGNED | NOT NULL, DEFAULT 0 | **Atomic counter** |
| `status` | ENUM | NOT NULL, DEFAULT 'active' | `active`, `exhausted`, `expired` |
| `invoice_id` | BIGINT UNSIGNED | FK → `invoices.id`, NULLABLE, ON DELETE SET NULL | Source invoice |
| `created_at` | TIMESTAMP | NULLABLE | |
| `updated_at` | TIMESTAMP | NULLABLE | |

**Indexes:**
- `patient_packages_patient_id_index`
- `patient_packages_status_index`

**Computed Property (Application Layer):**
```
remaining_sessions = total_sessions - used_sessions
is_exhausted = used_sessions >= total_sessions
is_expired = expiry_date < CURRENT_DATE
```

---

### 2.7 `appointments` (Scheduling Core)

| Column | Type | Constraints | Description |
| :--- | :--- | :--- | :--- |
| `id` | BIGINT UNSIGNED | PK, Auto Increment | |
| `appointment_no` | VARCHAR(30) | UNIQUE, NOT NULL | Format: `APT-YYYYMMDD-NNN` |
| `patient_id` | BIGINT UNSIGNED | FK → `patients.id`, ON DELETE CASCADE | |
| `therapist_id` | BIGINT UNSIGNED | FK → `users.id`, ON DELETE RESTRICT | Must be therapist role |
| `service_id` | BIGINT UNSIGNED | FK → `services.id`, ON DELETE RESTRICT | |
| `service_location` | ENUM | NOT NULL | `clinic`, `home_visit` |
| `home_address` | TEXT | NULLABLE | Required if home_visit |
| `home_landmark` | VARCHAR(255) | NULLABLE | Navigation aid |
| `travel_distance_km` | DECIMAL(6,2) | NOT NULL, DEFAULT 0.00 | Calculated/Manual |
| `travel_charge` | DECIMAL(10,2) | NOT NULL, DEFAULT 0.00 | Computed: distance × rate |
| `travel_buffer_minutes` | SMALLINT UNSIGNED | NOT NULL, DEFAULT 0 | Therapist transit buffer |
| `appointment_date` | DATE | NOT NULL | |
| `start_time` | TIME | NOT NULL | |
| `end_time` | TIME | NOT NULL | |
| `token_number` | SMALLINT UNSIGNED | NULLABLE | Daily queue (clinic only) |
| `status` | ENUM | NOT NULL, DEFAULT 'scheduled' | `scheduled`, `checked_in`, `in_progress`, `completed`, `cancelled`, `no_show` |
| `notes` | TEXT | NULLABLE | Receptionist notes |
| `created_at` | TIMESTAMP | NULLABLE | |
| `updated_at` | TIMESTAMP | NULLABLE | |

**Indexes:**
- `appointments_appointment_no_unique` (UNIQUE)
- `appointments_patient_id_index`
- `appointments_therapist_id_date_index` (composite)
- `appointments_date_status_index`
- `appointments_service_location_index`

---

### 2.8 `assessments` (Initial Clinical Evaluation)

| Column | Type | Constraints | Description |
| :--- | :--- | :--- | :--- |
| `id` | BIGINT UNSIGNED | PK, Auto Increment | |
| `patient_id` | BIGINT UNSIGNED | FK → `patients.id`, ON DELETE CASCADE | |
| `therapist_id` | BIGINT UNSIGNED | FK → `users.id`, ON DELETE RESTRICT | |
| `chief_complaint` | TEXT | NOT NULL | Primary reason for visit |
| `history_present_illness` | TEXT | NULLABLE | HPI narrative |
| `pain_scale_vas` | TINYINT UNSIGNED | NOT NULL | 0-10 Visual Analog Scale |
| `pain_body_areas` | JSON | NULLABLE | Array of anatomical codes (e.g., `["cervical", "lumbar"]`) |
| `range_of_motion_findings` | JSON | NULLABLE | Structured ROM measurements |
| `muscle_strength_findings` | JSON | NULLABLE | MMT grades |
| `special_tests_results` | JSON | NULLABLE | Provocative test outcomes |
| `provisional_diagnosis` | TEXT | NOT NULL | Clinical impression |
| `clinical_notes` | TEXT | NULLABLE | Free text |
| `recommended_sessions_count` | SMALLINT UNSIGNED | NOT NULL, DEFAULT 10 | Suggested treatment duration |
| `assessment_date` | DATE | NOT NULL | |
| `created_at` | TIMESTAMP | NULLABLE | |
| `updated_at` | TIMESTAMP | NULLABLE | |

---

### 2.9 `treatment_plans` (Longitudinal Care Roadmap)

| Column | Type | Constraints | Description |
| :--- | :--- | :--- | :--- |
| `id` | BIGINT UNSIGNED | PK, Auto Increment | |
| `patient_id` | BIGINT UNSIGNED | FK → `patients.id`, ON DELETE CASCADE | |
| `therapist_id` | BIGINT UNSIGNED | FK → `users.id`, ON DELETE RESTRICT | |
| `assessment_id` | BIGINT UNSIGNED | FK → `assessments.id`, NULLABLE, ON DELETE SET NULL | Origin assessment |
| `diagnosis` | VARCHAR(255) | NOT NULL | Confirmed diagnosis |
| `goals` | TEXT | NULLABLE | Short/Long term goals |
| `prescribed_sessions` | SMALLINT UNSIGNED | NOT NULL | Total planned |
| `completed_sessions` | SMALLINT UNSIGNED | NOT NULL, DEFAULT 0 | Running counter |
| `frequency_per_week` | TINYINT UNSIGNED | NOT NULL, DEFAULT 3 | Cadence |
| `start_date` | DATE | NOT NULL | |
| `estimated_end_date` | DATE | NULLABLE | Computed |
| `status` | ENUM | NOT NULL, DEFAULT 'active' | `active`, `completed`, `paused`, `cancelled` |
| `created_at` | TIMESTAMP | NULLABLE | |
| `updated_at` | TIMESTAMP | NULLABLE | |

---

### 2.10 `treatment_sessions` (Encounter Record - Clinical + Billing Nexus)

| Column | Type | Constraints | Description |
| :--- | :--- | :--- | :--- |
| `id` | BIGINT UNSIGNED | PK, Auto Increment | |
| `session_number` | SMALLINT UNSIGNED | NOT NULL | Sequence within treatment plan |
| `patient_id` | BIGINT UNSIGNED | FK → `patients.id`, ON DELETE CASCADE | |
| `therapist_id` | BIGINT UNSIGNED | FK → `users.id`, ON DELETE RESTRICT | |
| `treatment_plan_id` | BIGINT UNSIGNED | FK → `treatment_plans.id`, NULLABLE, ON DELETE SET NULL | |
| `appointment_id` | BIGINT UNSIGNED | FK → `appointments.id`, UNIQUE, ON DELETE SET NULL | One-to-One |
| `patient_package_id` | BIGINT UNSIGNED | FK → `patient_packages.id`, NULLABLE, ON DELETE SET NULL | Package deduction link |
| `session_date` | DATE | NOT NULL | |
| `start_time` | TIME | NULLABLE | Actual start |
| `end_time` | TIME | NULLABLE | Actual end |
| `subjective_notes` | TEXT | NULLABLE | Patient reported |
| `objective_findings` | TEXT | NULLABLE | Therapist observed |
| `modalities_used` | JSON | NULLABLE | Array: `["IFT", "Ultrasound", "Manual Therapy"]` |
| `exercises_done` | TEXT | NULLABLE | Free text or JSON summary |
| `current_pain_vas` | TINYINT UNSIGNED | NULLABLE | 0-10 post-treatment |
| `pain_body_areas` | JSON | NULLABLE | Current pain locations |
| `clinical_notes` | TEXT | NULLABLE | SOAP summary |
| `home_advice_given` | TEXT | NULLABLE | Patient education |
| `next_session_plan` | TEXT | NULLABLE | Therapist plan |
| `billing_type` | ENUM | NOT NULL | `per_session`, `package_deduction` |
| `payment_status` | ENUM | NOT NULL, DEFAULT 'unpaid' | `paid`, `unpaid`, `package_covered` |
| `created_at` | TIMESTAMP | NULLABLE | |
| `updated_at` | TIMESTAMP | NULLABLE | |

**Indexes:**
- `treatment_sessions_patient_id_date_index`
- `treatment_sessions_appointment_id_unique` (UNIQUE)
- `treatment_sessions_billing_type_index`

---

### 2.11 `invoices` (Financial Document)

| Column | Type | Constraints | Description |
| :--- | :--- | :--- | :--- |
| `id` | BIGINT UNSIGNED | PK, Auto Increment | |
| `invoice_no` | VARCHAR(30) | UNIQUE, NOT NULL | Format: `INV-YYYYMMDD-NNN` |
| `patient_id` | BIGINT UNSIGNED | FK → `patients.id`, ON DELETE RESTRICT | |
| `appointment_id` | BIGINT UNSIGNED | FK → `appointments.id`, NULLABLE, ON DELETE SET NULL | |
| `treatment_session_id` | BIGINT UNSIGNED | FK → `treatment_sessions.id`, NULLABLE, ON DELETE SET NULL | |
| `patient_package_id` | BIGINT UNSIGNED | FK → `patient_packages.id`, NULLABLE, ON DELETE SET NULL | |
| `billing_model` | ENUM | NOT NULL | `bill_per_session`, `package_upfront`, `consultation_only`, `consumables` |
| `service_amount` | DECIMAL(10,2) | NOT NULL, DEFAULT 0.00 | Base service fee |
| `travel_charge` | DECIMAL(10,2) | NOT NULL, DEFAULT 0.00 | Home visit surcharge |
| `consumables_amount` | DECIMAL(10,2) | NOT NULL, DEFAULT 0.00 | Supplies used |
| `discount_amount` | DECIMAL(10,2) | NOT NULL, DEFAULT 0.00 | Manual discount |
| `tax_percentage` | DECIMAL(5,2) | NOT NULL, DEFAULT 0.00 | GST/VAT % |
| `tax_amount` | DECIMAL(10,2) | NOT NULL, DEFAULT 0.00 | Computed |
| `total_amount` | DECIMAL(10,2) | NOT NULL | service + travel + consumables - discount + tax |
| `paid_amount` | DECIMAL(10,2) | NOT NULL, DEFAULT 0.00 | Aggregated from payments |
| `balance_amount` | DECIMAL(10,2) | NOT NULL | total - paid |
| `payment_status` | ENUM | NOT NULL, DEFAULT 'unpaid' | `paid`, `partial`, `unpaid` |
| `invoice_date` | DATE | NOT NULL | |
| `due_date` | DATE | NULLABLE | |
| `notes` | TEXT | NULLABLE | |
| `created_at` | TIMESTAMP | NULLABLE | |
| `updated_at` | TIMESTAMP | NULLABLE | |

**Indexes:**
- `invoices_invoice_no_unique` (UNIQUE)
- `invoices_patient_id_index`
- `invoices_payment_status_index`
- `invoices_invoice_date_index`

---

### 2.12 `payments` (Collection Records)

| Column | Type | Constraints | Description |
| :--- | :--- | :--- | :--- |
| `id` | BIGINT UNSIGNED | PK, Auto Increment | |
| `payment_no` | VARCHAR(30) | UNIQUE, NOT NULL | Format: `PAY-YYYYMMDD-NNN` |
| `invoice_id` | BIGINT UNSIGNED | FK → `invoices.id`, ON DELETE RESTRICT | |
| `patient_id` | BIGINT UNSIGNED | FK → `patients.id`, ON DELETE RESTRICT | Denormalized for reporting |
| `amount` | DECIMAL(10,2) | NOT NULL | |
| `payment_method` | ENUM | NOT NULL | `cash`, `upi`, `card`, `bank_transfer` |
| `transaction_ref` | VARCHAR(100) | NULLABLE | UPI ref, card last4, cheque no |
| `payment_date` | DATETIME | NOT NULL | Timestamp of collection |
| `received_by` | BIGINT UNSIGNED | FK → `users.id`, ON DELETE RESTRICT | Receptionist |
| `notes` | TEXT | NULLABLE | |
| `created_at` | TIMESTAMP | NULLABLE | |
| `updated_at` | TIMESTAMP | NULLABLE | |

**Indexes:**
- `payments_payment_no_unique` (UNIQUE)
- `payments_invoice_id_index`
- `payments_payment_date_index`

---

### 2.13 `exercises` (Therapeutic Exercise Library)

| Column | Type | Constraints | Description |
| :--- | :--- | :--- | :--- |
| `id` | BIGINT UNSIGNED | PK, Auto Increment | |
| `name` | VARCHAR(255) | NOT NULL | e.g., "Cat-Camel Mobilization" |
| `description` | TEXT | NULLABLE | |
| `target_body_part` | VARCHAR(100) | NOT NULL | `cervical`, `thoracic`, `lumbar`, `shoulder`, `elbow`, `wrist`, `hip`, `knee`, `ankle`, `general` |
| `category` | ENUM | NOT NULL | `strengthening`, `stretching`, `mobility`, `balance`, `aerobic`, `postural` |
| `difficulty_level` | ENUM | NOT NULL | `beginner`, `intermediate`, `advanced` |
| `instructions` | TEXT | NOT NULL | Step-by-step |
| `precautions` | TEXT | NULLABLE | Contraindications |
| `video_url` | VARCHAR(500) | NULLABLE | Demo video link |
| `image_url` | VARCHAR(500) | NULLABLE | Diagram/Photo |
| `equipment_needed` | JSON | NULLABLE | Array of equipment codes |
| `is_active` | BOOLEAN | NOT NULL, DEFAULT TRUE | |
| `created_at` | TIMESTAMP | NULLABLE | |
| `updated_at` | TIMESTAMP | NULLABLE | |

**Indexes:**
- `exercises_target_body_part_index`
- `exercises_category_index`

---

### 2.14 `prescribed_exercises` (Patient-Specific Prescription)

| Column | Type | Constraints | Description |
| :--- | :--- | :--- | :--- |
| `id` | BIGINT UNSIGNED | PK, Auto Increment | |
| `patient_id` | BIGINT UNSIGNED | FK → `patients.id`, ON DELETE CASCADE | |
| `exercise_id` | BIGINT UNSIGNED | FK → `exercises.id`, ON DELETE RESTRICT | |
| `treatment_plan_id` | BIGINT UNSIGNED | FK → `treatment_plans.id`, NULLABLE, ON DELETE SET NULL | |
| `prescribed_by` | BIGINT UNSIGNED | FK → `users.id`, ON DELETE RESTRICT | Therapist |
| `sets` | TINYINT UNSIGNED | NOT NULL, DEFAULT 3 | |
| `repetitions` | TINYINT UNSIGNED | NOT NULL, DEFAULT 10 | |
| `hold_seconds` | SMALLINT UNSIGNED | NULLABLE | For stretches/isometrics |
| `frequency_times_daily` | TINYINT UNSIGNED | NOT NULL, DEFAULT 2 | Daily frequency |
| `duration_weeks` | TINYINT UNSIGNED | NULLABLE | Prescription duration |
| `start_date` | DATE | NOT NULL | |
| `end_date` | DATE | NULLABLE | |
| `instructions` | TEXT | NULLABLE | Patient-specific cues |
| `status` | ENUM | NOT NULL, DEFAULT 'active' | `active`, `completed`, `discontinued` |
| `created_at` | TIMESTAMP | NULLABLE | |
| `updated_at` | TIMESTAMP | NULLABLE | |

---

### 2.15 `equipment` (Asset Tracking)

| Column | Type | Constraints | Description |
| :--- | :--- | :--- | :--- |
| `id` | BIGINT UNSIGNED | PK, Auto Increment | |
| `equipment_code` | VARCHAR(50) | UNIQUE, NOT NULL | Asset tag |
| `name` | VARCHAR(255) | NOT NULL | |
| `category` | VARCHAR(100) | NOT NULL | `electrotherapy`, `exercise`, `mobilization`, `assessment`, `consumable` |
| `brand` | VARCHAR(100) | NULLABLE | |
| `model` | VARCHAR(100) | NULLABLE | |
| `serial_number` | VARCHAR(100) | NULLABLE | |
| `purchase_date` | DATE | NULLABLE | |
| `purchase_cost` | DECIMAL(10,2) | NULLABLE | |
| `is_portable` | BOOLEAN | NOT NULL, DEFAULT FALSE | Home visit eligible |
| `current_location` | ENUM | NOT NULL, DEFAULT 'clinic' | `clinic`, `assigned_to_home_visit`, `in_transit`, `storage` |
| `assigned_to` | BIGINT UNSIGNED | FK → `users.id`, NULLABLE, ON DELETE SET NULL | Therapist custody |
| `status` | ENUM | NOT NULL, DEFAULT 'operational' | `operational`, `under_maintenance`, `out_of_order`, `retired` |
| `last_maintenance_date` | DATE | NULLABLE | |
| `next_maintenance_due` | DATE | NULLABLE | |
| `notes` | TEXT | NULLABLE | |
| `created_at` | TIMESTAMP | NULLABLE | |
| `updated_at` | TIMESTAMP | NULLABLE | |

---

## 3. Foreign Key Constraint Rules Summary

| Child Table | Parent Table | On Delete | On Update |
| :--- | :--- | :--- | :--- |
| `therapist_profiles` | `users` | CASCADE | CASCADE |
| `appointments` | `patients` | CASCADE | CASCADE |
| `appointments` | `users` (therapist) | RESTRICT | CASCADE |
| `appointments` | `services` | RESTRICT | CASCADE |
| `patient_packages` | `patients` | CASCADE | CASCADE |
| `patient_packages` | `packages` | RESTRICT | CASCADE |
| `patient_packages` | `invoices` | SET NULL | CASCADE |
| `treatment_sessions` | `patients` | CASCADE | CASCADE |
| `treatment_sessions` | `users` (therapist) | RESTRICT | CASCADE |
| `treatment_sessions` | `treatment_plans` | SET NULL | CASCADE |
| `treatment_sessions` | `appointments` | SET NULL | CASCADE |
| `treatment_sessions` | `patient_packages` | SET NULL | CASCADE |
| `invoices` | `patients` | RESTRICT | CASCADE |
| `invoices` | `appointments` | SET NULL | CASCADE |
| `invoices` | `treatment_sessions` | SET NULL | CASCADE |
| `invoices` | `patient_packages` | SET NULL | CASCADE |
| `payments` | `invoices` | RESTRICT | CASCADE |
| `payments` | `patients` | RESTRICT | CASCADE |
| `payments` | `users` (received_by) | RESTRICT | CASCADE |
| `prescribed_exercises` | `patients` | CASCADE | CASCADE |
| `prescribed_exercises` | `exercises` | RESTRICT | CASCADE |
| `prescribed_exercises` | `treatment_plans` | SET NULL | CASCADE |
| `prescribed_exercises` | `users` (prescribed_by) | RESTRICT | CASCADE |
| `equipment` | `users` (assigned_to) | SET NULL | CASCADE |
| `assessments` | `patients` | CASCADE | CASCADE |
| `assessments` | `users` (therapist) | RESTRICT | CASCADE |
| `treatment_plans` | `patients` | CASCADE | CASCADE |
| `treatment_plans` | `users` (therapist) | RESTRICT | CASCADE |
| `treatment_plans` | `assessments` | SET NULL | CASCADE |

---

## 4. JSON Column Specifications

### 4.1 `assessments.pain_body_areas` / `treatment_sessions.pain_body_areas`
```json
["cervical", "thoracic", "lumbar", "shoulder_left", "shoulder_right", "elbow_left", "elbow_right", "wrist_left", "wrist_right", "hip_left", "hip_right", "knee_left", "knee_right", "ankle_left", "ankle_right"]
```

### 4.2 `assessments.range_of_motion_findings`
```json
{
  "cervical": {"flexion": 50, "extension": 60, "rotation_left": 70, "rotation_right": 70},
  "shoulder_left": {"flexion": 160, "abduction": 150, "external_rotation": 80}
}
```

### 4.3 `assessments.muscle_strength_findings`
```json
{
  "deltoid": 4,
  "biceps": 5,
  "quadriceps": 4
}
```
*Scale: 0-5 MRC Grading*

### 4.4 `treatment_sessions.modalities_used`
```json
["IFT", "TENS", "Ultrasound", "Dry Needling", "Traction", "Manual Therapy", "Hot Pack", "Cold Pack"]
```

### 4.5 `exercises.equipment_needed`
```json
["THERABAND_BLUE", "GYM_BALL_65CM", "FOAM_ROLLER"]
```

---

## 5. Critical Concurrency Requirements (Spring Boot Implementation)

### 5.1 Package Session Deduction - Pessimistic Locking
```java
@Transactional
@Lock(LockModeType.PESSIMISTIC_WRITE)
public PatientPackage deductSession(Long patientPackageId) {
    PatientPackage pkg = patientPackageRepository.findById(patientPackageId).orElseThrow();
    if (pkg.getUsedSessions() >= pkg.getTotalSessions()) {
        throw new PackageExhaustedException();
    }
    pkg.setUsedSessions(pkg.getUsedSessions() + 1);
    if (pkg.getUsedSessions() >= pkg.getTotalSessions()) {
        pkg.setStatus(PackageStatus.EXHAUSTED);
    }
    return patientPackageRepository.save(pkg);
}
```

### 5.2 Daily Sequential Number Generation (Appointment, Invoice, Payment)
```java
@Transactional
public String generateNextSequence(String prefix, LocalDate date) {
    // SELECT COUNT(*) FOR UPDATE WHERE date = ? 
    // Or use DB sequence with date partition
    long count = sequenceRepository.countByPrefixAndDate(prefix, date) + 1;
    return String.format("%s-%s-%03d", prefix, date.format(DateTimeFormatter.BASIC_ISO_DATE), count);
}
```

---

## 6. Migration to Spring Data JPA - Entity Mapping Notes

| Laravel Feature | Spring Boot Equivalent |
| :--- | :--- |
| `$table->id()` | `@Id @GeneratedValue(strategy = GenerationType.IDENTITY) Long id` |
| `$table->foreignId()->constrained()->cascadeOnDelete()` | `@ManyToOne @JoinColumn(onDelete = ForeignKey.CASCADE)` |
| `$table->foreignId()->constrained()->nullOnDelete()` | `@ManyToOne @JoinColumn(onDelete = ForeignKey.SET_NULL)` |
| `$table->json()` | `@Column(columnDefinition = "jsonb")` + `@JdbcTypeCode(SqlTypes.JSON)` |
| `$table->enum()` | `@Enumerated(EnumType.STRING)` + custom enum class |
| `$table->decimal(10,2)` | `BigDecimal` with `@Column(precision = 10, scale = 2)` |
| `created_at` / `updated_at` | `@CreatedDate` / `@LastModifiedDate` + `@EntityListeners(AuditingEntityListener.class)` |
