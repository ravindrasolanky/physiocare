# PhysioCare - Appointments & Scheduling Module Specification

> **Target Platform:** Spring Boot 4.x (Java 21+) + React 19 with TypeScript strict mode and Vite (Function components only)  
> **Source Platform:** Laravel 13.x (PHP 8.3)  
> **Database:** MySQL 8.0 / PostgreSQL 16 / Oracle 21c (Dialect-agnostic JPA + JPQL)  
> **Source Reference:** Laravel `Appointment` Model, `AppointmentsController`, Blade Views (`appointments/index`, `create`, `calendar`), Token Queue Logic  
> **Core Entity:** `appointments` table + `services` catalog

---

## 1. Module Overview

The Appointments & Scheduling module manages the complete lifecycle of patient bookings for both **clinic-based sessions** and **domiciliary (home visit)** appointments. It handles therapist availability, daily token queue management for walk-ins, travel logistics for home visits, and seamless transition to treatment sessions.

### Key Capabilities:
- **Dual-Mode Scheduling:** Clinic (token queue) vs Home Visit (address + travel calculation)
- **Therapist Calendar:** Conflict detection, slot management, buffer times
- **Token Queue:** Daily auto-incrementing token numbers for clinic appointments
- **Travel Logistics:** Distance calculation, travel charges, therapist transit buffers
- **Status State Machine:** Scheduled → Checked-In → In-Progress → Completed/Cancelled/No-Show

---

## 2. API Endpoints

### 2.1 Appointment CRUD

| Method | Endpoint | Description | Roles | Response DTO |
| :--- | :--- | :--- | :--- | :--- |
| `GET` | `/api/v1/appointments` | Paginated, filterable list | ADMIN, THERAPIST, RECEPTIONIST | `Page<AppointmentListDTO>` |
| `GET` | `/api/v1/appointments/calendar` | Calendar view (date range + therapist) | ADMIN, THERAPIST, RECEPTIONIST | `List<AppointmentCalendarDTO>` |
| `GET` | `/api/v1/appointments/today` | Today's schedule (queue + home visits) | ADMIN, THERAPIST, RECEPTIONIST | `TodayScheduleDTO` |
| `GET` | `/api/v1/appointments/{id}` | Full appointment detail | ADMIN, THERAPIST, RECEPTIONIST | `AppointmentDetailDTO` |
| `POST` | `/api/v1/appointments` | Book new appointment | ADMIN, RECEPTIONIST, THERAPIST* | `AppointmentDetailDTO` |
| `PUT` | `/api/v1/appointments/{id}` | Update appointment (pre-check-in) | ADMIN, RECEPTIONIST | `AppointmentDetailDTO` |
| `PATCH` | `/api/v1/appointments/{id}/status` | Transition status | ADMIN, THERAPIST, RECEPTIONIST | `AppointmentDetailDTO` |
| `DELETE` | `/api/v1/appointments/{id}` | Cancel/Delete | ADMIN, RECEPTIONIST | `204 No Content` |

*Therapist can only create home visits for themselves

### 2.2 Status Transitions (State Machine)

| Method | Endpoint | From Status | To Status | Allowed Roles |
| :--- | :--- | :--- | :--- | :--- |
| `PATCH` | `/{id}/check-in` | SCHEDULED | CHECKED_IN | ADMIN, RECEPTIONIST |
| `PATCH` | `/{id}/start` | CHECKED_IN | IN_PROGRESS | ADMIN, THERAPIST |
| `PATCH` | `/{id}/complete` | IN_PROGRESS | COMPLETED | ADMIN, THERAPIST |
| `PATCH` | `/{id}/cancel` | SCHEDULED, CHECKED_IN | CANCELLED | ADMIN, RECEPTIONIST, THERAPIST |
| `PATCH` | `/{id}/no-show` | SCHEDULED, CHECKED_IN | NO_SHOW | ADMIN, RECEPTIONIST |

### 2.3 Token Queue Management (Clinic Only)

| Method | Endpoint | Description | Roles |
| :--- | :--- | :--- | :--- |
| `GET` | `/api/v1/appointments/queue/today` | Today's token queue | ADMIN, THERAPIST, RECEPTIONIST |
| `POST` | `/api/v1/appointments/queue/next` | Call next token (increment served) | ADMIN, RECEPTIONIST |
| `POST` | `/api/v1/appointments/queue/{id}/recall` | Recall specific token | ADMIN, RECEPTIONIST |
| `PATCH` | `/api/v1/appointments/queue/{id}/skip` | Mark token as skipped | ADMIN, RECEPTIONIST |

### 2.4 Availability & Slots

| Method | Endpoint | Description | Roles |
| :--- | :--- | :--- | :--- |
| `GET` | `/api/v1/appointments/availability` | Available slots for date/therapist/service | ADMIN, RECEPTIONIST, THERAPIST |
| `GET` | `/api/v1/appointments/therapists/{id}/schedule` | Therapist weekly schedule template | ADMIN, THERAPIST |

---

## 3. Data Transfer Objects (DTOs)

### 3.1 AppointmentListDTO (List View)
```json
{
  "id": 456,
  "appointmentNo": "APT-20261210-003",
  "patient": {
    "id": 123,
    "patientUid": "PHY-2026-0042",
    "fullName": "Rajesh Kumar",
    "phone": "+91-9876512340"
  },
  "therapist": {
    "id": 5,
    "name": "Dr. Priya Sharma"
  },
  "service": {
    "id": 1,
    "name": "Physiotherapy Session",
    "serviceType": "CLINIC_SESSION"
  },
  "serviceLocation": "CLINIC",
  "appointmentDate": "2026-12-10",
  "startTime": "10:30",
  "endTime": "11:15",
  "tokenNumber": 3,
  "status": "SCHEDULED",
  "travelDistanceKm": 0.00,
  "travelCharge": 0.00
}
```

### 3.2 AppointmentDetailDTO (Full)
```json
{
  "id": 456,
  "appointmentNo": "APT-20261210-003",
  "patientId": 123,
  "therapistId": 5,
  "serviceId": 1,
  "serviceLocation": "HOME_VISIT",
  "homeAddress": "456 Indiranagar, Bangalore - 560038",
  "homeLandmark": "Near Metro Station",
  "latitude": 12.9789,
  "longitude": 77.6412,
  "travelDistanceKm": 12.5,
  "travelCharge": 187.50,
  "travelBufferMinutes": 30,
  "appointmentDate": "2026-12-10",
  "startTime": "14:00",
  "endTime": "14:45",
  "tokenNumber": null,
  "status": "SCHEDULED",
  "notes": "Patient prefers afternoon",
  "createdAt": "2026-12-09T11:00:00Z",
  "updatedAt": "2026-12-09T11:00:00Z",
  "canCheckIn": true,
  "canStart": false,
  "canComplete": false,
  "linkedSessionId": null
}
```

### 3.3 Create Appointment Request
```json
POST /api/v1/appointments

{
  "patientId": 123,                    // Required
  "therapistId": 5,                    // Required
  "serviceId": 1,                      // Required
  "serviceLocation": "HOME_VISIT",     // Required: CLINIC, HOME_VISIT
  "homeAddress": "456 Indiranagar...", // Required if HOME_VISIT
  "homeLandmark": "Near Metro",        // Optional
  "latitude": 12.9789,                 // Optional (auto-geocode if address)
  "longitude": 77.6412,                // Optional
  "appointmentDate": "2026-12-10",     // Required, >= today
  "startTime": "14:00",                // Required
  "endTime": "14:45",                  // Optional (calc from slot duration)
  "travelBufferMinutes": 30,           // Optional, default from settings
  "notes": "Patient prefers afternoon" // Optional
}
```

### 3.4 TodayScheduleDTO (Dashboard View)
```json
{
  "date": "2026-12-10",
  "clinicQueue": [
    {
      "id": 450,
      "appointmentNo": "APT-20261210-001",
      "patientName": "Amit Singh",
      "tokenNumber": 1,
      "status": "CHECKED_IN",
      "therapistName": "Dr. Priya Sharma",
      "serviceName": "Physiotherapy Session",
      "waitTimeMinutes": 15
    }
  ],
  "homeVisits": [
    {
      "id": 456,
      "appointmentNo": "APT-20261210-003",
      "patientName": "Rajesh Kumar",
      "therapistName": "Dr. Priya Sharma",
      "startTime": "14:00",
      "endTime": "14:45",
      "address": "456 Indiranagar...",
      "travelDistanceKm": 12.5,
      "travelBufferMinutes": 30,
      "status": "SCHEDULED"
    }
  ],
  "summary": {
    "totalAppointments": 12,
    "clinicCount": 8,
    "homeVisitCount": 4,
    "checkedInCount": 3,
    "completedCount": 5,
    "pendingCount": 4
  }
}
```

### 3.5 Availability Response
```json
GET /api/v1/appointments/availability?date=2026-12-10&therapistId=5&serviceId=1

{
  "date": "2026-12-10",
  "therapistId": 5,
  "slotDurationMinutes": 45,
  "clinicStartTime": "09:00",
  "clinicEndTime": "20:00",
  "availableSlots": [
    { "startTime": "09:00", "endTime": "09:45", "isAvailable": true },
    { "startTime": "09:45", "endTime": "10:30", "isAvailable": false, "blockedBy": "APT-20261210-001" },
    { "startTime": "10:30", "endTime": "11:15", "isAvailable": true }
  ],
  "homeVisitAvailability": true  // Based on therapist's isAvailableForHomeVisits + buffer
}
```

---

## 4. Business Rules & Validation

### 4.1 Appointment Number Generation (`APT-YYYYMMDD-NNN`)
```java
@Transactional
public String generateAppointmentNo(LocalDate date) {
    String prefix = settings.getAppointmentPrefix(); // "APT"
    String dateStr = date.format(DateTimeFormatter.BASIC_ISO_DATE); // 20261210
    long count = appointmentRepository.countByAppointmentDate(date) + 1;
    return String.format("%s-%s-%03d", prefix, dateStr, count);
}
```

### 4.2 Clinic Token Number Assignment
- **Auto-assigned on Check-In** (not at booking)
- **Daily Sequence:** 1, 2, 3... per calendar day
- **Logic:** `tokenNumber = count of clinic appointments for date with status >= CHECKED_IN + 1`
- **Race Condition:** `SELECT ... FOR UPDATE` on daily counter row

### 4.3 Home Visit Travel Calculation
| Input | Source | Calculation |
| :--- | :--- | :--- |
| `travelDistanceKm` | Manual entry OR Google Maps API (patient lat/lng → clinic lat/lng) | Haversine formula or API |
| `travelCharge` | `travelDistanceKm * settings.travelRatePerKm` | Minimum `settings.minTravelCharge` |
| `travelBufferMinutes` | Therapist profile default + distance buffer | `baseBuffer + (distanceKm * 2)` |

### 4.4 Conflict Detection (Double Booking Prevention)
```java
@PreAuthorize("hasAnyRole('ADMIN', 'RECEPTIONIST')")
public Appointment createAppointment(CreateAppointmentRequest req) {
    // Clinic: Check therapist has no overlapping appointment on same date/time
    boolean conflict = appointmentRepository.existsOverlapping(
        req.getTherapistId(), 
        req.getAppointmentDate(), 
        req.getStartTime(), 
        req.getEndTime(),
        ServiceLocation.CLINIC
    );
    
    // Home Visit: Check therapist has no overlapping INCLUDING travel buffers
    if (req.getServiceLocation() == ServiceLocation.HOME_VISIT) {
        LocalTime bufferStart = req.getStartTime().minusMinutes(req.getTravelBufferMinutes());
        LocalTime bufferEnd = req.getEndTime().plusMinutes(req.getTravelBufferMinutes());
        conflict = appointmentRepository.existsOverlappingWithBuffer(
            req.getTherapistId(), 
            req.getAppointmentDate(), 
            bufferStart, 
            bufferEnd
        );
    }
    
    if (conflict && !settings.isAllowDoubleBooking()) {
        throw new TherapistDoubleBookedException();
    }
    // ... create
}
```

### 4.5 Status Transition Rules
```
SCHEDULED 
  ├─ CHECK_IN (Receptionist) → CHECKED_IN
  ├─ CANCEL (Receptionist/Therapist/Admin) → CANCELLED
  └─ NO_SHOW (Receptionist/Admin, after grace period) → NO_SHOW

CHECKED_IN
  ├─ START (Therapist) → IN_PROGRESS
  ├─ CANCEL → CANCELLED
  └─ NO_SHOW → NO_SHOW

IN_PROGRESS
  ├─ COMPLETE (Therapist) → COMPLETED + Create TreatmentSession
  └─ (Cannot cancel - session already started)

COMPLETED, CANCELLED, NO_SHOW → TERMINAL (no further transitions)
```

### 4.6 Appointment → Treatment Session Linkage
- **One-to-One:** Each `COMPLETED` appointment creates exactly one `TreatmentSession`
- **Trigger:** `AppointmentService.complete()` → `TreatmentSessionService.createFromAppointment()`
- **Rollback:** If session creation fails, appointment stays `IN_PROGRESS` with error flag

---

## 5. Search & Filtering

### 5.1 List Endpoint Query Parameters
```
GET /api/v1/appointments?
  page=0&size=20&
  sort=appointmentDate,desc&sort=startTime,asc&
  date=2026-12-10&
  dateFrom=2026-12-01&dateTo=2026-12-31&
  therapistId=5&
  patientId=123&
  status=SCHEDULED,CHECKED_IN&
  serviceLocation=CLINIC&
  hasSession=false
```

### 5.2 Calendar View Parameters
```
GET /api/v1/appointments/calendar?
  start=2026-12-01&end=2026-12-31&
  therapistId=5&
  view=week  // day, week, month
```

---

## 6. Frontend Components (React)

### 6.1 Appointment Calendar (`/appointments/calendar`)
- **FullCalendar.io** or **react-big-calendar** integration
- **Views:** Month, Week, Day, Agenda
- **Color Coding:** 
  - Blue: Clinic (token assigned)
  - Green: Home Visit
  - Gray: Completed
  - Red: Cancelled/No-Show
- **Drag & Drop:** Reschedule (Receptionist/Admin only)
- **Click:** Quick view modal → Full detail page

### 6.2 Today's Dashboard (`/appointments/today`)
- **Split View:** Left = Clinic Token Queue, Right = Home Visits Timeline
- **Queue Actions:** Call Next, Recall, Skip, Check-In, View Patient
- **Home Visit Actions:** Start Navigation (maps), Call Patient, Start Session
- **Real-time Updates:** WebSocket/SSE for token changes

### 6.3 Booking Wizard (`/appointments/new`)
- **Step 1:** Patient Search/Select (autocomplete)
- **Step 2:** Service & Location Select (Clinic vs Home Visit)
- **Step 3:** Therapist & Date/Time Slot Picker (availability grid)
- **Step 4:** Home Visit Details (address, landmark, auto-geocode)
- **Step 5:** Confirmation & Auto-calculate Travel Charge

---

## 7. Integration Events

| Event | Payload | Consumers |
| :--- | :--- | :--- |
| `AppointmentBookedEvent` | `appointmentId, patientId, therapistId, date, location` | NotificationService (SMS/Email confirmation), CalendarSync |
| `AppointmentCheckedInEvent` | `appointmentId, tokenNumber` | QueueDisplayService (TV screen), TherapistNotification |
| `AppointmentCompletedEvent` | `appointmentId, sessionId` | BillingService (auto-generate invoice), TreatmentSessionService |
| `AppointmentCancelledEvent` | `appointmentId, reason, cancelledBy` | NotificationService, SlotReleaseService |
| `TokenCalledEvent` | `tokenNumber, patientName, therapistName` | DisplayBoardService, AudioAnnouncementService |

---

## 8. Data Migration Notes

| Laravel Pattern | Spring Boot Implementation |
| :--- | :--- |
| `Appointment::with('patient', 'therapist', 'service')` | `@EntityGraph` or JPA `JOIN FETCH` |
| `$appointment->token_number` auto on check-in | Domain service method `assignTokenNumber()` called in `checkIn()` |
| `$appointment->travel_charge` computed | `@PrePersist`/`@PreUpdate` or service calculation |
| Status enum casting | `@Enumerated(EnumType.STRING)` + custom `AppointmentStatus` enum |

---

## 9. Edge Cases & Error Handling

| Scenario | HTTP Status | Error Code | Message |
| :--- | :--- | :--- | :--- |
| Therapist double-booked (clinic) | `409` | `THERAPIST_CONFLICT` | "Therapist has overlapping clinic appointment at this time" |
| Therapist double-booked (home visit buffer) | `409` | `THERAPIST_TRAVEL_CONFLICT` | "Insufficient travel buffer for home visit" |
| Home visit address missing | `400` | `MISSING_HOME_ADDRESS` | "Home address is required for home visit appointments" |
| Travel distance exceeds max | `400` | `TRAVEL_DISTANCE_EXCEEDED` | "Distance 30km exceeds maximum 25km. Admin approval required" |
| Appointment in past | `400` | `INVALID_APPOINTMENT_DATE` | "Cannot book appointments for past dates" |
| Invalid status transition | `409` | `INVALID_STATUS_TRANSITION` | "Cannot transition from COMPLETED to CHECKED_IN" |
| Token already assigned | `409` | `TOKEN_ALREADY_ASSIGNED` | "Token number already assigned for this appointment" |
