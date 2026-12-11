# PhysioCare - System Overview & Architecture Specification

> **Target Platform:** Spring Boot 4.x (Java 21+) + React 19 with TypeScript strict mode and Vite (Function components only)  
> **Source Platform:** Laravel 13.x (PHP 8.3)  
> **Document Purpose:** Complete functional and technical requirements specification to rebuild the PhysioCare application as a decoupled, microservices-ready REST API with a modern single-page frontend.

---

## 1. Executive Summary

PhysioCare is an enterprise Physiotherapy & Rehabilitation Center Management Platform engineered to handle clinical EMR (Electronic Medical Records), domiciliary home visits, physical therapy package management, dual-model billing, exercise prescription, and staff operations.

### Key Core Capabilities:
1. **Dual-Engine Billing System:** 
   - **Pay-Per-Session (Pay-As-You-Go):** Single encounter invoicing calculating base service rate, home travel charges (distance/rate), and physical consumables.
   - **Prepaid Therapy Packages:** 10/20-session upfront bundled purchasing with automated atomic session punch-card deduction and concurrency locking.
2. **Domiciliary & In-Clinic Operations:**
   - **Clinic Mode:** Token-based daily queue assignment (`token_number`).
   - **Home Visit Mode:** Location tracking (address, landmarks, GPS coordinates), travel distance calculations, custom travel surcharges, and therapist schedule buffer management.
3. **Clinical EMR & VAS Pain Velocity:**
   - Visual Analog Scale (VAS 0–10) pain level tracking per encounter.
   - Clinical Modality logging (IFT, TENS, Ultrasound, Dry Needling, Traction, Manual Therapy, etc.).
   - Subjective/Objective initial assessment and multi-session treatment plan lifecycle.
4. **Digital Home Care & Exercise Prescription:**
   - Target body region catalog (Cervical, Lumbar, Knee, Shoulder, Ankle, etc.).
   - Prescription generator targeting specific sets, reps, hold durations, and daily frequencies.
5. **Role-Tailored Portals:**
   - **Therapist Dashboard:** Clinical schedules, home visit queues, treatment plan progress, zero financial visibility.
   - **Receptionist Dashboard:** Daily desk collections, queue management, invoice issuance, unpaid balance tracking.
   - **Admin Portal:** Complete financial overhead, therapist workload analytics, system configuration.

---

## 2. High-Level Target System Architecture

```
                  ┌─────────────────────────────────────────┐
                  │   React 19 + TypeScript strict + Vite   │
                  │   Tailwind CSS v4 + Axios / TanStack    │
                  │   Function components only              │
                  └────────────────────┬────────────────────┘
                                       │ REST APIs / JSON
                                       ▼
                  ┌─────────────────────────────────────────┐
                  │    Spring Boot 4.x REST API Gateway     │
                  │   Spring Security 7 + JWT Authentication│
                  │   Jackson 3 for JSON serialization      │
                  └────────────────────┬────────────────────┘
                                       │
        ┌──────────────────────────────┼──────────────────────────────┐
        ▼                              ▼                              ▼
┌──────────────┐              ┌────────────────┐              ┌──────────────┐
│ Auth & Users │              │ EMR & Clinical │              │   Billing    │
│   Service    │              │    Service     │              │   Engine     │
└───────┬──────┘              └───────┬────────┘              └───────┬──────┘
        │                             │                               │
        └─────────────────────────────┴───────────────────────────────┘
                                       │ JPA / Hibernate (Spring Data)
                                       ▼
                  ┌─────────────────────────────────────────┐
                  │       PostgreSQL / MySQL Database       │
                  └─────────────────────────────────────────┘
```

---

## 3. Technology Stack Mapping Matrix

| Layer | Source Stack (Laravel) | Target Stack (Spring Boot + React) |
| :--- | :--- | :--- |
| **Backend Framework** | Laravel 13.x (PHP 8.3) | Spring Boot 4.x (Java 21+) |
| **Security / Auth** | Laravel Auth Session / Sanctum | Spring Security 7 + JWT Tokens |
| **Persistence** | Eloquent ORM | Spring Data JPA / Hibernate |
| **Database** | MySQL 8.0 | PostgreSQL 16 / MySQL 8.0 |
| **Concurrency Control**| `lockForUpdate()` (InnoDB DB Lock) | `@Lock(LockModeType.PESSIMISTIC_WRITE)` |
| **Frontend Framework** | Blade Templates + Alpine.js | React 19 + TypeScript (strict mode, function components only) |
| **Styling** | Tailwind CSS v4 | Tailwind CSS v4 |
| **Build Tool** | Vite + Laravel Plugin | Vite + React Plugin (SWC) |
| **JSON Serialization** | Laravel JSON Resources | Jackson 3 |
| **API Format** | Server-rendered Blade HTML / REST | Pure JSON REST API |

---

## 4. Global System Identifiers & Auto-Generation Formats

| Entity | Format Pattern | Example | Generation Rule |
| :--- | :--- | :--- | :--- |
| **Patient UID** | `PHY-{YYYY}-{0000}` | `PHY-2026-0001` | Sequential count of registered patients in current calendar year + 1, left-padded to 4 digits. |
| **Appointment Code** | `APT-{YYYYMMDD}-{000d}` | `APT-20261210-003` | Sequential count of scheduled appointments on target date + 1, left-padded to 3 digits. |
| **Invoice Number** | `INV-{YYYYMMDD}-{000d}` | `INV-20261210-014` | Daily global count of generated invoices + 1, left-padded to 3 digits. |
| **Payment Receipt #** | `PAY-{YYYYMMDD}-{000d}` | `PAY-20261210-009` | Daily global count of payment transactions + 1, left-padded to 3 digits. |
| **Daily Token No.** | Integer (`1, 2, 3...`) | `12` | Daily sequence count of `clinic` appointments for that day. |

---

## 5. Security & Multi-Tenant Data Access Principles

1. **Stateful vs Stateless Transposition:**
   - Source uses session cookies with CSRF protection.
   - Target API MUST use stateless **JWT (JSON Web Tokens)** passed in `Authorization: Bearer <token>` header.
2. **Field-Level Data Masking & RBAC Filtering:**
   - **Therapists:** MUST NOT receive financial endpoints (`/api/v1/billing/*`) or invoice payload data. API endpoints returning patient encounters to therapists MUST drop invoice totals, per-session rates, and revenue aggregations.
   - **Receptionists:** Full access to financial collections, appointment scheduling, patient demographic creation. Restricted from editing clinical assessments.
   - **Admins:** Complete permission scope across all endpoints.
3. **Transaction Boundary Constraints:**
   - All financial operations (package purchase, single session billing) and session attendance deductions MUST be wrapped in explicit DB transactions (`@Transactional`).
