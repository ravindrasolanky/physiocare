# PhysioCare - Equipment Tracking & Asset Management Specification

> **Target Platform:** Spring Boot 4.x (Java 21+) + React 19 with TypeScript strict mode and Vite (Function components only)  
> **Source Platform:** Laravel 13.x (PHP 8.3)  
> **Database:** MySQL 8.0 / PostgreSQL 16 / Oracle 21c (Dialect-agnostic JPA + JPQL)  
> **Source Reference:** Laravel `Equipment` Model + `equipment` migration  
> **Core Entity:** `equipment` table

---

## 1. Module Overview

The Equipment Tracking module manages the clinic's **physical therapy asset inventory** with a focus on **home-visit portability** and **maintenance scheduling**. Unlike a full CMMS, this module is streamlined for physiotherapy workflows: therapists check out portable equipment for domiciliary visits and return it, while the system tracks service intervals and operational status.

### 1.1 Scope

- **Asset Registry**: Master catalog of equipment with categories, serial numbers, purchase info, and portability flag
- **Location Tracking**: Simple two-state location (`clinic` ↔ `assigned_to_home_visit`) for home visit check-out/check-in
- **Maintenance Scheduling**: Service intervals with `last_serviced_date` and `next_service_due` for preventive maintenance
- **Status State Machine**: `operational` → `under_maintenance` → `out_of_order` transitions
- **QR/Barcode Ready**: `equipment_code` serves as unique asset tag for quick scanning

### 1.2 Key Design Decisions

| Decision | Implementation |
|----------|----------------|
| **Flat Model (No Assignment Table)** | Assignment is implicit via `current_location = 'assigned_to_home_visit'` + the appointment/session context. No separate `equipment_assignments` table. |
| **No Maintenance Log Table** | Only next/last service dates tracked on the equipment record. Full CMMS work orders are out of scope. |
| **Portability as Primary Filter** | `is_portable = true` is the gate for home-visit eligibility. Only portable equipment appears in home-visit check-out UI. |
| **Therapist Accountability via Session** | Who has the equipment is inferred from the `Appointment.therapist_id` where `service_location = 'HOME_VISIT'` and equipment was checked out. |

### 1.3 Data Model Summary

```
equipment (Asset Registry + Tracking)
    ├── id (PK, BIGINT UNSIGNED, Auto Increment)
    ├── name (VARCHAR 255, NOT NULL)                    -- e.g., "Ultrasound Pro 3000"
    ├── equipment_code (VARCHAR 50, UNIQUE, NOT NULL)   -- Asset tag: "US-001", "TENS-003"
    ├── category (VARCHAR 100, NOT NULL)                -- electrotherapy | exercise | mobilization | assessment | consumable
    ├── brand (VARCHAR 100, NULLABLE)
    ├── model (VARCHAR 100, NULLABLE)
    ├── serial_number (VARCHAR 100, NULLABLE)
    ├── purchase_date (DATE, NULLABLE)
    ├── purchase_cost (DECIMAL 10,2, NULLABLE)          -- For asset depreciation tracking
    ├── is_portable (BOOLEAN, NOT NULL, DEFAULT FALSE)  -- Home visit eligible
    ├── current_location (ENUM, NOT NULL, DEFAULT 'clinic')
    │       VALUES: 'clinic', 'assigned_to_home_visit'
    ├── assigned_to (BIGINT UNSIGNED, FK → users.id, NULLABLE, ON DELETE SET NULL)  -- Therapist custody
    ├── status (ENUM, NOT NULL, DEFAULT 'operational')
    │       VALUES: 'operational', 'under_maintenance', 'out_of_order', 'retired'
    ├── last_maintenance_date (DATE, NULLABLE)
    ├── next_maintenance_due (DATE, NULLABLE)
    ├── notes (TEXT, NULLABLE)
    ├── created_at (TIMESTAMP, NULLABLE)
    └── updated_at (TIMESTAMP, NULLABLE)
```

> **Note:** The `category`, `brand`, `model`, `purchase_cost`, `assigned_to`, and `retired` status values exist in the database schema (02_database_schema.md) but are not yet exposed in the Laravel `Equipment` model `$fillable`. The Spring Boot implementation SHOULD include all columns for completeness.

---

## 2. API Endpoints

### 2.1 Equipment CRUD (Admin + Therapist Read)

| Method | Endpoint | Description | Roles | Response |
|--------|----------|-------------|-------|----------|
| `GET` | `/api/v1/equipment` | Paginated, filterable equipment list | ADMIN, THERAPIST, RECEPTIONIST | `Page<EquipmentDTO>` |
| `GET` | `/api/v1/equipment/{id}` | Single equipment detail | ADMIN, THERAPIST, RECEPTIONIST | `EquipmentDetailDTO` |
| `POST` | `/api/v1/equipment` | Create new equipment asset | ADMIN | `EquipmentDetailDTO` |
| `PUT` | `/api/v1/equipment/{id}` | Update equipment details | ADMIN | `EquipmentDetailDTO` |
| `DELETE` | `/api/v1/equipment/{id}` | Retire equipment (soft: status=retired) | ADMIN | `204 No Content` |

### 2.2 Home Visit Check-Out / Check-In (Therapist + Admin)

| Method | Endpoint | Description | Roles | Request Body |
|--------|----------|-------------|-------|--------------|
| `POST` | `/api/v1/equipment/{id}/checkout` | Assign to home visit | THERAPIST (own), ADMIN | `{ "appointmentId": Long, "therapistId": Long }` |
| `POST` | `/api/v1/equipment/{id}/checkin` | Return from home visit | THERAPIST (own), ADMIN | `{ "conditionNotes": String }` |
| `GET` | `/api/v1/equipment/portable-available` | List portable equipment at clinic | THERAPIST, ADMIN, RECEPTIONIST | `List<EquipmentDTO>` |

### 2.3 Maintenance Management (Admin)

| Method | Endpoint | Description | Roles | Request Body |
|--------|----------|-------------|-------|--------------|
| `PATCH` | `/api/v1/equipment/{id}/service` | Record service completion | ADMIN | `{ "serviceDate": Date, "nextDueDate": Date, "notes": String }` |
| `PATCH` | `/api/v1/equipment/{id}/status` | Change operational status | ADMIN | `{ "status": Enum, "reason": String }` |
| `GET` | `/api/v1/equipment/maintenance-due` | Equipment due/overdue for service | ADMIN | `List<EquipmentMaintenanceDTO>` |

### 2.4 Search & Filter

| Method | Endpoint | Description |
|--------|----------|-------------|
| `GET` | `/api/v1/equipment/search` | Advanced search with filters |
| `GET` | `/api/v1/equipment/by-code/{equipmentCode}` | Lookup by asset tag (QR/barcode scan) |

---

## 3. Data Transfer Objects (DTOs)

### 3.1 EquipmentDTO (List View)

```json
{
  "id": 1,
  "equipmentCode": "US-001",
  "name": "Ultrasound Pro 3000",
  "category": "electrotherapy",
  "brand": "Chattanooga",
  "model": "Intelect Mobile 2",
  "serialNumber": "SN789456",
  "isPortable": true,
  "currentLocation": "CLINIC",
  "status": "OPERATIONAL",
  "purchaseDate": "2024-01-15",
  "purchaseCost": "45000.00",
  "lastMaintenanceDate": "2025-06-10",
  "nextMaintenanceDue": "2025-12-10",
  "assignedToTherapist": null,
  "maintenanceStatus": "DUE_SOON",
  "createdAt": "2024-01-15T10:00:00Z"
}
```

**Enums:**
- `category`: `ELECTROTHERAPY`, `EXERCISE`, `MOBILIZATION`, `ASSESSMENT`, `CONSUMABLE`
- `currentLocation`: `CLINIC`, `ASSIGNED_TO_HOME_VISIT`
- `status`: `OPERATIONAL`, `UNDER_MAINTENANCE`, `OUT_OF_ORDER`, `RETIRED`
- `maintenanceStatus` (derived): `UP_TO_DATE`, `DUE_SOON` (≤30 days), `OVERDUE`

### 3.2 EquipmentDetailDTO (Full View)

```json
{
  "id": 1,
  "equipmentCode": "US-001",
  "name": "Ultrasound Pro 3000",
  "category": "electrotherapy",
  "brand": "Chattanooga",
  "model": "Intelect Mobile 2",
  "serialNumber": "SN789456",
  "isPortable": true,
  "currentLocation": "ASSIGNED_TO_HOME_VISIT",
  "status": "OPERATIONAL",
  "purchaseDate": "2024-01-15",
  "purchaseCost": "45000.00",
  "lastMaintenanceDate": "2025-06-10",
  "nextMaintenanceDue": "2025-12-10",
  "assignedToTherapist": {
    "id": 5,
    "fullName": "Dr. Priya Sharma",
    "employeeCode": "THR-005"
  },
  "currentAssignment": {
    "appointmentId": 1024,
    "appointmentCode": "APT-20251210-003",
    "patientName": "Amit Patel",
    "patientUid": "PHY-2025-0102",
    "checkedOutAt": "2025-12-10T08:30:00Z",
    "expectedReturnAt": "2025-12-10T12:00:00Z"
  },
  "notes": "Probe cover replaced 2025-06-10",
  "maintenanceHistory": [
    { "date": "2025-06-10", "type": "PREVENTIVE", "notes": "Calibration + probe cover", "performedBy": "Biomed" },
    { "date": "2024-12-10", "type": "PREVENTIVE", "notes": "Annual calibration", "performedBy": "Biomed" }
  ],
  "createdAt": "2024-01-15T10:00:00Z",
  "updatedAt": "2025-12-10T08:30:00Z"
}
```

### 3.3 EquipmentCreateDTO / EquipmentUpdateDTO

```json
{
  "name": "TENS Unit Dual Channel",
  "equipmentCode": "TENS-005",
  "category": "electrotherapy",
  "brand": "Omron",
  "model": "HV-F128",
  "serialNumber": "SN112233",
  "isPortable": true,
  "purchaseDate": "2025-03-01",
  "purchaseCost": "8500.00",
  "lastMaintenanceDate": "2025-03-01",
  "nextMaintenanceDue": "2025-09-01",
  "notes": "Includes 4 electrode packs"
}
```

**Validation Rules:**
- `equipmentCode`: Required, unique, max 50 chars, pattern `^[A-Z0-9\-]+$`
- `name`: Required, max 255 chars
- `category`: Required, must be valid enum
- `isPortable`: Boolean, defaults to false
- `purchaseCost`: Optional, decimal(10,2), min 0
- `nextMaintenanceDue`: Optional, must be ≥ `lastMaintenanceDate` if both provided

### 3.4 CheckOutRequestDTO / CheckInRequestDTO

```json
// CheckOutRequestDTO
{
  "appointmentId": 1024,
  "therapistId": 5,
  "expectedReturnAt": "2025-12-10T12:00:00Z"
}

// CheckInRequestDTO
{
  "conditionNotes": "Returned clean, electrodes 80% remaining"
}
```

### 3.5 EquipmentMaintenanceDTO (Due/Overdue List)

```json
{
  "id": 1,
  "equipmentCode": "US-001",
  "name": "Ultrasound Pro 3000",
  "category": "electrotherapy",
  "lastMaintenanceDate": "2025-06-10",
  "nextMaintenanceDue": "2025-12-10",
  "daysOverdue": 5,
  "maintenanceStatus": "OVERDUE",
  "currentLocation": "CLINIC",
  "status": "OPERATIONAL"
}
```

---

## 4. Business Rules

### 4.1 Equipment Code Generation

- **Format**: Category prefix (2-4 chars) + sequential number: `US-001`, `TENS-003`, `EX-007`, `MOB-001`, `ASM-002`
- **Prefix Mapping**: `electrotherapy`→`US`/`TENS`/`IFT`, `exercise`→`EX`, `mobilization`→`MOB`, `assessment`→`ASM`, `consumable`→`CON`
- **Uniqueness**: Enforced at DB level (`UNIQUE` constraint). Application validates prefix format on create.

### 4.2 Portability & Home Visit Eligibility

| Rule | Enforcement |
|------|-------------|
| Only `is_portable = true` equipment can be checked out for home visits | API `checkout` endpoint validates; UI filters portable-only |
| Non-portable equipment (`is_portable = false`) always stays at `CLINIC` | `current_location` cannot be set to `assigned_to_home_visit` |
| Equipment at `assigned_to_home_visit` cannot be checked out again | Status check prevents double-booking |

### 4.3 Check-Out / Check-In Workflow

```
CLINIC (operational)
    │
    ├── CHECK-OUT (therapist + appointment)
    │   ├── Validate: status = OPERATIONAL
    │   ├── Validate: is_portable = true
    │   ├── Validate: current_location = CLINIC
    │   ├── Set: current_location = ASSIGNED_TO_HOME_VISIT
    │   ├── Set: assigned_to = therapistId
    │   └── Create audit log (implicit via appointment link)
    │
    ▼
ASSIGNED_TO_HOME_VISIT (operational)
    │
    ├── CHECK-IN (therapist)
    │   ├── Validate: current_location = ASSIGNED_TO_HOME_VISIT
    │   ├── Validate: assigned_to = current therapist (or Admin override)
    │   ├── Set: current_location = CLINIC
    │   ├── Set: assigned_to = NULL
    │   └── Record conditionNotes
    │
    ▼
CLINIC (operational)
```

### 4.4 Maintenance Scheduling

| Rule | Detail |
|------|--------|
| **Service Interval** | Configurable per equipment category (default: 6 months for electrotherapy, 12 months for exercise/mobilization) |
| **Due Calculation** | `next_maintenance_due` = `last_maintenance_date` + interval |
| **Status Transitions** | `OPERATIONAL` → `UNDER_MAINTENANCE` (when service starts) → `OPERATIONAL` (when service completes) |
| **Overdue Alert** | `maintenanceStatus = OVERDUE` when `next_maintenance_due < TODAY` |
| **Due Soon Alert** | `maintenanceStatus = DUE_SOON` when `next_maintenance_due ≤ TODAY + 30 days` |
| **Blocked Check-Out** | Equipment with `status = UNDER_MAINTENANCE` or `OUT_OF_ORDER` cannot be checked out |

### 4.5 Status State Machine

```
OPERATIONAL
    │
    ├── Service Started ──────────────────► UNDER_MAINTENANCE
    │           │                                    │
    │           │ Service Completed                  │ Service Failed / Unrepairable
    │           ▼                                    ▼
    │       OPERATIONAL                        OUT_OF_ORDER
    │           │                                    │
    │           │ Retired / Disposed                 │ Repaired
    │           ▼                                    ▼
    └──────► RETIRED ◄────────────────────────────────┘
```

**Transition Rules:**
| From | To | Trigger | Required Role |
|------|-----|---------|---------------|
| `OPERATIONAL` | `UNDER_MAINTENANCE` | Admin starts service | ADMIN |
| `UNDER_MAINTENANCE` | `OPERATIONAL` | Admin completes service | ADMIN |
| `UNDER_MAINTENANCE` | `OUT_OF_ORDER` | Admin marks unrepairable | ADMIN |
| `OUT_OF_ORDER` | `OPERATIONAL` | Admin confirms repair | ADMIN |
| Any | `RETIRED` | Admin retires asset | ADMIN |

### 4.6 Therapist Assignment Accountability

- **Implicit Assignment**: When equipment is checked out for a home visit, `assigned_to` = therapistId from the appointment
- **Single Custody**: One therapist at a time (enforced by `current_location` check)
- **Audit Trail**: Appointment → Session linkage provides who/when/where
- **Override**: Admin can force check-in (reassign `assigned_to = NULL`, `current_location = CLINIC`)

### 4.7 Deletion / Retirement

- **Hard Delete**: NOT ALLOWED (referential integrity with appointments/sessions)
- **Soft Retire**: `status = RETIRED` + `current_location = CLINIC` + `assigned_to = NULL`
- **Retired Equipment**: Excluded from default lists, hidden from check-out UI, appears in "Retired Assets" report

---

## 5. Frontend Components (React)

### 5.1 Equipment Grid (Admin/Manager)

- **Layout**: Responsive card grid (4-col desktop, 2-col tablet, 1-col mobile)
- **Card Fields**: Equipment code (large), name, category badge, status badge (color-coded), location icon, maintenance due indicator (green/yellow/red dot)
- **Actions**: View, Edit, Service, Retire, QR Code
- **Filters**: Category, Status, Location, Portability, Maintenance Status (Up-to-date / Due Soon / Overdue)

### 5.2 Equipment Detail Modal / Page

- **Tabs**: Overview | Maintenance History | Assignment History | Documents
- **Overview**: All fields + current assignment card (if checked out)
- **Maintenance History**: Timeline of service records (date, type, notes, vendor)
- **Assignment History**: List of home visit check-outs (date, therapist, patient, appointment)

### 5.3 Home Visit Check-Out Panel (Therapist)

- **Trigger**: "Check Out Equipment" button on home visit appointment card
- **List**: Portable equipment at clinic (filterable by category)
- **Selection**: Checkbox multi-select for multiple items
- **Confirmation**: Shows appointment details, expected return time
- **QR Scan**: Camera input to scan `equipment_code` for quick add

### 5.4 Home Visit Check-In Panel (Therapist)

- **Trigger**: "Check In Equipment" on completed home visit appointment
- **List**: Currently assigned equipment for this therapist
- **Condition**: Text area for condition notes per item
- **Bulk Check-In**: Single button for all items

### 5.5 Maintenance Dashboard (Admin)

- **KPIs**: Total assets, Overdue count, Due this month, Under maintenance
- **Table**: Equipment due/overdue with days overdue, category, last service
- **Actions**: "Record Service" inline, "Schedule Service" (creates task/reminder)
- **Export**: CSV of maintenance schedule

### 5.6 QR/Barcode Scanner Component

- **Library**: `@zxing/library` or `html5-qrcode`
- **Mode**: Continuous scan → lookup by `equipment_code` → navigate to detail or check-out
- **Fallback**: Manual code entry input

---

## 6. Search & Filter Specifications

### 6.1 Equipment List Filters

| Filter | Type | Options / Format |
|--------|------|------------------|
| `category` | Multi-select enum | `ELECTROTHERAPY`, `EXERCISE`, `MOBILIZATION`, `ASSESSMENT`, `CONSUMABLE` |
| `status` | Multi-select enum | `OPERATIONAL`, `UNDER_MAINTENANCE`, `OUT_OF_ORDER`, `RETIRED` |
| `currentLocation` | Multi-select enum | `CLINIC`, `ASSIGNED_TO_HOME_VISIT` |
| `isPortable` | Boolean | `true` / `false` |
| `maintenanceStatus` | Multi-select derived | `UP_TO_DATE`, `DUE_SOON`, `OVERDUE` |
| `assignedToTherapist` | Single select | Therapist ID (only when location = ASSIGNED_TO_HOME_VISIT) |
| `search` | Text | Partial match on: name, equipmentCode, serialNumber, brand, model |
| `purchaseDateFrom` / `purchaseDateTo` | Date range | ISO 8601 |
| `nextMaintenanceDueFrom` / `nextMaintenanceDueTo` | Date range | ISO 8601 |

### 6.2 Sorting

Default: `equipmentCode ASC`
Options: `name`, `category`, `status`, `currentLocation`, `nextMaintenanceDue`, `purchaseDate`, `createdAt`

---

## 7. Integration Events

| Event | Trigger | Payload | Consumers |
|-------|---------|---------|-----------|
| `EquipmentCreated` | POST /equipment | EquipmentDetailDTO | Audit, Asset Register |
| `EquipmentUpdated` | PUT /equipment/{id} | EquipmentDetailDTO | Audit |
| `EquipmentCheckedOut` | POST /equipment/{id}/checkout | `{ equipmentId, appointmentId, therapistId, checkedOutAt, expectedReturnAt }` | Appointment, Notification (reminder), Audit |
| `EquipmentCheckedIn` | POST /equipment/{id}/checkin | `{ equipmentId, appointmentId, therapistId, checkedInAt, conditionNotes }` | Appointment, Audit |
| `EquipmentServiced` | PATCH /equipment/{id}/service | `{ equipmentId, serviceDate, nextDueDate, notes, performedBy }` | Maintenance Schedule, Audit |
| `EquipmentStatusChanged` | PATCH /equipment/{id}/status | `{ equipmentId, oldStatus, newStatus, reason }` | Audit, Alerting (if OUT_OF_ORDER) |
| `EquipmentRetired` | DELETE /equipment/{id} | `{ equipmentId, retiredAt, reason }` | Asset Register, Audit |
| `MaintenanceDueSoon` | Scheduled job (daily) | `{ equipmentId, dueDate, daysUntilDue }` | Notification (Admin), Maintenance Dashboard |
| `MaintenanceOverdue` | Scheduled job (daily) | `{ equipmentId, dueDate, daysOverdue }` | Alerting (Admin), Maintenance Dashboard |

---

## 8. Data Migration (Laravel → Spring Boot)

### 8.1 Entity Mapping

| Laravel | Spring Boot (JPA) |
|---------|-------------------|
| `Equipment` model | `Equipment` @Entity |
| `$fillable` array | `@Column` annotations on fields |
| `$casts` (boolean, date) | `@Convert` / native Java types |
| `current_location` enum | `@Enumerated(EnumType.STRING)` |
| `status` enum | `@Enumerated(EnumType.STRING)` |
| `assigned_to` FK | `@ManyToOne(fetch=LAZY) @JoinColumn(name="assigned_to")` |

### 8.2 Enum Definitions (Java)

```java
public enum EquipmentCategory {
    ELECTROTHERAPY, EXERCISE, MOBILIZATION, ASSESSMENT, CONSUMABLE
}

public enum EquipmentLocation {
    CLINIC, ASSIGNED_TO_HOME_VISIT
}

public enum EquipmentStatus {
    OPERATIONAL, UNDER_MAINTENANCE, OUT_OF_ORDER, RETIRED
}

public enum MaintenanceStatus {
    UP_TO_DATE, DUE_SOON, OVERDUE
}
```

### 8.3 Derived Fields (Computed in Service/Projection)

- `maintenanceStatus`: Calculate from `nextMaintenanceDue` vs `LocalDate.now()`
- `daysOverdue`: `ChronoUnit.DAYS.between(nextMaintenanceDue, LocalDate.now())` when overdue
- `currentAssignment`: Join with `Appointment` where `therapistId = equipment.assignedTo` AND `serviceLocation = HOME_VISIT` AND appointment date = today

### 8.4 Repository Queries (Spring Data JPA)

```java
interface EquipmentRepository extends JpaRepository<Equipment, Long> {
    Page<Equipment> findByFilters(
        List<EquipmentCategory> categories,
        List<EquipmentStatus> statuses,
        List<EquipmentLocation> locations,
        Boolean isPortable,
        String search,
        Pageable pageable
    );
    
    List<Equipment> findPortableAvailableAtClinic();
    
    @Query("SELECT e FROM Equipment e WHERE e.nextMaintenanceDue <= :date AND e.status = 'OPERATIONAL'")
    List<Equipment> findMaintenanceDueBefore(LocalDate date);
    
    Optional<Equipment> findByEquipmentCode(String code);
}
```

---

## 9. Audit & Compliance

### 9.1 Audit Fields (Auto-managed)

| Field | Source |
|-------|--------|
| `created_at` | `@CreatedDate` / `AuditingEntityListener` |
| `updated_at` | `@LastModifiedDate` |
| `created_by` | `@CreatedBy` (SecurityContext) |
| `updated_by` | `@LastModifiedBy` |

### 9.2 Audit Events (Separate Audit Table)

| Action | Entity | Key Fields |
|--------|--------|------------|
| `EQUIPMENT_CREATE` | Equipment | all fields |
| `EQUIPMENT_UPDATE` | Equipment | changed fields (diff) |
| `EQUIPMENT_CHECK_OUT` | Equipment | equipmentId, therapistId, appointmentId, timestamp |
| `EQUIPMENT_CHECK_IN` | Equipment | equipmentId, therapistId, appointmentId, timestamp, conditionNotes |
| `EQUIPMENT_SERVICE` | Equipment | equipmentId, serviceDate, nextDueDate, performedBy, notes |
| `EQUIPMENT_STATUS_CHANGE` | Equipment | equipmentId, oldStatus, newStatus, reason, timestamp |
| `EQUIPMENT_RETIRE` | Equipment | equipmentId, reason, timestamp |

### 9.3 Compliance Requirements

- **Asset Register**: Complete custody chain for regulatory inspection
- **Calibration Certificates**: Stored as documents (future: link to document management)
- **Depreciation Tracking**: `purchase_cost` + `purchase_date` for finance
- **Disposal Record**: `RETIRED` status + audit log = compliant disposal trail

---

## 10. Spring Boot Implementation Notes

### 10.1 Service Layer Methods

```java
@Service
@Transactional
public class EquipmentService {
    
    // CRUD
    EquipmentDTO create(EquipmentCreateDTO dto);
    EquipmentDTO update(Long id, EquipmentUpdateDTO dto);
    void retire(Long id, String reason);
    
    // Check-out/In
    @Transactional
    EquipmentDTO checkout(Long equipmentId, CheckoutRequestDTO dto);
    
    @Transactional
    EquipmentDTO checkin(Long equipmentId, CheckinRequestDTO dto);
    
    // Admin override check-in
    @Transactional
    EquipmentDTO forceCheckin(Long equipmentId, String adminReason);
    
    // Maintenance
    @Transactional
    EquipmentDTO recordService(Long equipmentId, ServiceRecordDTO dto);
    
    @Transactional
    EquipmentDTO changeStatus(Long equipmentId, EquipmentStatus newStatus, String reason);
    
    // Queries
    Page<EquipmentDTO> search(EquipmentFilterDTO filter, Pageable pageable);
    List<EquipmentDTO> getPortableAvailableAtClinic();
    List<EquipmentMaintenanceDTO> getMaintenanceDue();
}
```

### 10.2 Concurrency Control

- **Check-Out**: `@Lock(LockModeType.PESSIMISTIC_WRITE)` on equipment row during checkout to prevent double-booking
- **Check-In**: Same pessimistic lock
- **Service Recording**: Optimistic locking via `@Version` on Equipment entity

### 10.3 Security (Spring Security)

```java
@PreAuthorize("hasRole('ADMIN')")
@PostMapping("/equipment")

@PreAuthorize("hasAnyRole('ADMIN','THERAPIST','RECEPTIONIST')")
@GetMapping("/equipment")

@PreAuthorize("hasRole('ADMIN') or @equipmentSecurity.isAssignedTherapist(#equipmentId, authentication)")
@PostMapping("/equipment/{id}/checkout")

@PreAuthorize("hasRole('ADMIN')")
@PatchMapping("/equipment/{id}/service")
```

---

## 11. Future Enhancements (Out of Scope for MVP)

| Feature | Description |
|---------|-------------|
| **Equipment Assignments Table** | Full history with check-out/in timestamps, condition photos, digital signatures |
| **Maintenance Work Orders** | Vendor management, parts inventory, cost tracking, SLA monitoring |
| **QR Code Generation** | Auto-generate printable QR labels on equipment creation |
| **Geo-fencing** | GPS validation that equipment returned to clinic coordinates |
| **Utilization Analytics** | Usage hours, therapist preferences, ROI per asset |
| **Consumable Tracking** | Stock levels for electrodes, gel, pads with reorder alerts |
| **Calibration Certificate Management** | Document upload, expiry alerts, vendor portal |
| **Mobile App Offline Sync** | PWA for therapists to check-out/in without connectivity |

---

## 12. Cross-References

- **Appointments Scheduling** (`06_appointments_scheduling.md`): Home visit appointment context for check-out
- **Treatment Sessions** (`07_treatment_sessions.md`): Session records link to equipment used
- **User Roles** (`01_user_roles_and_permissions.md`): RBAC for equipment actions
- **Database Schema** (`02_database_schema.md`): Complete `equipment` table definition with FKs