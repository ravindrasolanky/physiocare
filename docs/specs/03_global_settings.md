# PhysioCare - Global Settings & Configuration Specification

> **Target Platform:** Spring Boot 4.x (Java 21+) + React 19 with TypeScript strict mode and Vite (Function components only)  
> **Source Platform:** Laravel 13.x (PHP 8.3)  
> **Database:** MySQL 8.0 / PostgreSQL 16 / Oracle 21c (Dialect-agnostic JPA + JPQL)  
> **Source Reference:** Laravel `settings` table (if exists), `.env` configs, config files

---

## 1. Application-Level Configuration (Spring Boot `application.yml`)

### 1.1 Server & Runtime
```yaml
server:
  port: 8080
  servlet:
    context-path: /api
    session:
      timeout: 30m

spring:
  application:
    name: physiocare-api
  profiles:
    active: ${SPRING_PROFILES_ACTIVE:dev}
  jackson:
    serialization:
      write-dates-as-timestamps: false
    default-property-inclusion: non_null
```

### 1.2 Database (PostgreSQL Primary)
```yaml
spring:
  datasource:
    url: jdbc:postgresql://${DB_HOST:localhost}:${DB_PORT:5432}/${DB_NAME:physiocare}
    username: ${DB_USER:physio_app}
    password: ${DB_PASSWORD:}
    hikari:
      maximum-pool-size: 20
      minimum-idle: 5
      connection-timeout: 30000
      idle-timeout: 600000
      max-lifetime: 1800000

  jpa:
    hibernate:
      ddl-auto: validate
    properties:
      hibernate:
        dialect: org.hibernate.dialect.PostgreSQLDialect
        format_sql: true
        jdbc:
          lob:
            non_contextual_creation: true
        default_batch_fetch_size: 20
    open-in-view: false

  flyway:
    enabled: true
    baseline-on-migrate: true
    locations: classpath:db/migration
```

### 1.3 Security & JWT
```yaml
app:
  security:
    jwt:
      secret: ${JWT_SECRET:CHANGE_ME_IN_PRODUCTION_MIN_256_BITS}
      access-token-ttl-minutes: 15
      refresh-token-ttl-days: 7
      issuer: physiocare
      audience: physiocare-client
    cors:
      allowed-origins: ${CORS_ORIGINS:http://localhost:5173,http://localhost:3000}
      allowed-methods: GET,POST,PUT,PATCH,DELETE,OPTIONS
      allowed-headers: "*"
      allow-credentials: true
    password:
      min-length: 8
      require-uppercase: true
      require-lowercase: true
      require-digit: true
      require-special: true
```

---

## 2. Business Rules Configuration (Database-Backed Settings Table)

> These settings are **runtime-configurable** via Admin UI and stored in a `system_settings` table. They control billing logic, clinical defaults, and operational parameters.

### 2.1 Settings Table Schema
```sql
CREATE TABLE system_settings (
    id BIGSERIAL PRIMARY KEY,
    setting_key VARCHAR(100) NOT NULL UNIQUE,
    setting_value TEXT NOT NULL,           -- JSON or scalar
    setting_type VARCHAR(20) NOT NULL,     -- 'string', 'number', 'boolean', 'json'
    category VARCHAR(50) NOT NULL,         -- 'billing', 'clinical', 'scheduling', 'clinic', 'general'
    description TEXT,
    is_public BOOLEAN DEFAULT FALSE,       -- Expose to frontend (non-admin)
    created_at TIMESTAMP DEFAULT NOW(),
    updated_at TIMESTAMP DEFAULT NOW()
);
```

### 2.2 Billing Settings (`category: 'billing'`)

| Key | Type | Default | Description |
| :--- | :--- | :--- | :--- |
| `billing.tax_percentage` | number | `18.0` | GST/VAT % applied to all invoices |
| `billing.travel_rate_per_km` | number | `15.00` | ₹ per km for home visit travel charge |
| `billing.min_travel_charge` | number | `100.00` | Minimum travel fee regardless of distance |
| `billing.max_travel_distance_km` | number | `25.0` | Beyond this requires admin approval |
| `billing.invoice_prefix` | string | `"INV"` | Invoice number prefix |
| `billing.payment_prefix` | string | `"PAY"` | Payment receipt prefix |
| `billing.appointment_prefix` | string | `"APT"` | Appointment code prefix |
| `billing.patient_uid_prefix` | string | `"PHY"` | Patient UID prefix |
| `billing.enable_package_auto_expiry` | boolean | `true` | Auto-mark packages expired after validity_days |
| `billing.package_expiry_grace_days` | number | `7` | Grace period after expiry_date |
| `billing.rounding_mode` | string | `"HALF_UP"` | Decimal rounding: HALF_UP, HALF_EVEN, DOWN |
| `billing.currency_code` | string | `"INR"` | ISO 4217 currency |
| `billing.currency_symbol` | string | `"₹"` | Display symbol |

### 2.3 Clinical Settings (`category: 'clinical'`)

| Key | Type | Default | Description |
| :--- | :--- | :--- | :--- |
| `clinical.default_session_duration_minutes` | number | `45` | Default appointment slot length |
| `clinical.default_consultation_fee` | number | `500.00` | Base clinic session rate |
| `clinical.default_home_visit_fee` | number | `800.00` | Base domiciliary rate |
| `clinical.vas_scale_max` | number | `10` | VAS pain scale maximum |
| `clinical.default_treatment_frequency_per_week` | number | `3` | Default treatment plan frequency |
| `clinical.default_recommended_sessions` | number | `10` | Default assessment recommendation |
| `clinical.modalities_master_list` | json | `[...]` | Allowed modality codes for validation |
| `clinical.body_parts_master_list` | json | `[...]` | Anatomical region codes for pain mapping |
| `clinical.enable_pain_body_area_required` | boolean | `true` | Require pain location on assessment/session |
| `clinical.enable_modalities_required` | boolean | `false` | Require at least one modality per session |

### 2.4 Scheduling Settings (`category: 'scheduling'`)

| Key | Type | Default | Description |
| :--- | :--- | :--- | :--- |
| `scheduling.clinic_start_time` | string | `"09:00"` | Daily clinic opening (24h format) |
| `scheduling.clinic_end_time` | string | `"20:00"` | Daily clinic closing |
| `scheduling.slot_duration_minutes` | number | `45` | Default slot granularity |
| `scheduling.max_advance_booking_days` | number | `60` | How far ahead patients can book |
| `scheduling.min_cancellation_notice_hours` | number | `2` | Minimum notice for free cancellation |
| `scheduling.enable_token_auto_assign` | boolean | `true` | Auto-assign token_number on check-in |
| `scheduling.home_visit_buffer_default_minutes` | number | `30` | Default travel buffer for therapists |
| `scheduling.allow_double_booking` | boolean | `false` | Prevent overlapping therapist appointments |
| `scheduling.weekend_enabled` | boolean | `true` | Allow appointments on Sundays |

### 2.5 Clinic Identity Settings (`category: 'clinic'`)

| Key | Type | Default | Description |
| :--- | :--- | :--- | :--- |
| `clinic.name` | string | `"PhysioCare Rehabilitation Center"` | Legal/Display name |
| `clinic.tagline` | string | `"Movement Restored"` | Marketing tagline |
| `clinic.address` | string | `""` | Full address for invoices |
| `clinic.phone` | string | `""` | Contact phone |
| `clinic.email` | string | `""` | Contact email |
| `clinic.gst_number` | string | `""` | GSTIN for tax invoices |
| `clinic.license_number` | string | `""` | Clinical establishment license |
| `clinic.logo_url` | string | `""` | Logo for PDF/reports |
| `clinic.footer_note` | string | `"Thank you for choosing PhysioCare"` | Invoice footer |
| `clinic.timezone` | string | `"Asia/Kolkata"` | IANA timezone |

### 2.6 General/UI Settings (`category: 'general'`)

| Key | Type | Default | Description |
| :--- | :--- | :--- | :--- |
| `general.date_format` | string | `"dd-MM-yyyy"` | Display date format |
| `general.time_format` | string | `"HH:mm"` | Display time format |
| `general.datetime_format` | string | `"dd-MM-yyyy HH:mm"` | Combined format |
| `general.pagination_default_size` | number | `20` | Default page size for lists |
| `general.pagination_max_size` | number | `100` | Max allowed page size |
| `general.session_timeout_warning_minutes` | number | `5` | Idle warning before auto-logout |
| `general.enable_audit_log` | boolean | `true` | Log all CRUD on sensitive entities |
| `general.maintenance_mode` | boolean | `false` | Global maintenance flag |

---

## 3. Environment-Specific Overrides

### 3.1 Development (`application-dev.yml`)
```yaml
spring:
  jpa:
    show-sql: true
    properties:
      hibernate:
        format_sql: true
  flyway:
    clean-disabled: false

app:
  security:
    cors:
      allowed-origins: "http://localhost:5173,http://127.0.0.1:5173"
  logging:
    level:
      com.physiocare: DEBUG
      org.hibernate.SQL: DEBUG
      org.hibernate.type.descriptor.sql.BasicBinder: TRACE
```

### 3.2 Production (`application-prod.yml`)
```yaml
server:
  ssl:
    enabled: true
    key-store: ${SSL_KEYSTORE_PATH}
    key-store-password: ${SSL_KEYSTORE_PASSWORD}
    key-store-type: PKCS12

spring:
  jpa:
    show-sql: false
  flyway:
    clean-disabled: true

app:
  security:
    jwt:
      secret: ${JWT_SECRET}  # MUST be provided via env
    cors:
      allowed-origins: ${CORS_ORIGINS}  # Restricted to production domains
  logging:
    level:
      root: WARN
      com.physiocare: INFO
```

---

## 4. Feature Flags (Runtime Toggles)

| Flag Key | Default | Description |
| :--- | :--- | :--- |
| `feature.patient_portal_enabled` | `false` | Enable PATIENT role & self-service UI |
| `feature.telehealth_enabled` | `false` | Video consultation integration ready |
| `feature.inventory_consumables` | `true` | Track consumables per session |
| `feature.equipment_tracking` | `true` | Asset management module |
| `feature.multi_clinic` | `false` | Multi-branch support (future) |
| `feature.sms_notifications` | `false` | Twilio/Provider integration |
| `feature.email_notifications` | `true` | SMTP transactional emails |
| `feature.whatsapp_notifications` | `false` | WhatsApp Business API |
| `feature.pdf_invoice_generation` | `true` | Server-side PDF (iText/Flying Saucer) |

---

## 5. Spring Boot Configuration Properties Binding

```java
@ConfigurationProperties(prefix = "app.billing")
@Data
public class BillingProperties {
    private BigDecimal taxPercentage = new BigDecimal("18.0");
    private BigDecimal travelRatePerKm = new BigDecimal("15.00");
    private BigDecimal minTravelCharge = new BigDecimal("100.00");
    private BigDecimal maxTravelDistanceKm = new BigDecimal("25.0");
    private String invoicePrefix = "INV";
    private String paymentPrefix = "PAY";
    private String appointmentPrefix = "APT";
    private String patientUidPrefix = "PHY";
    private boolean enablePackageAutoExpiry = true;
    private int packageExpiryGraceDays = 7;
    private RoundingMode roundingMode = RoundingMode.HALF_UP;
    private String currencyCode = "INR";
    private String currencySymbol = "₹";
}

@ConfigurationProperties(prefix = "app.clinical")
@Data
public class ClinicalProperties {
    private int defaultSessionDurationMinutes = 45;
    private BigDecimal defaultConsultationFee = new BigDecimal("500.00");
    private BigDecimal defaultHomeVisitFee = new BigDecimal("800.00");
    private int vasScaleMax = 10;
    private int defaultTreatmentFrequencyPerWeek = 3;
    private int defaultRecommendedSessions = 10;
    private List<String> modalitiesMasterList = List.of(
        "IFT", "TENS", "Ultrasound", "Dry Needling", 
        "Traction", "Manual Therapy", "Hot Pack", "Cold Pack",
        "Paraffin Wax", "Contrast Bath", "CPM", "Biofeedback"
    );
    private List<String> bodyPartsMasterList = List.of(
        "cervical", "thoracic", "lumbar", "sacral",
        "shoulder_left", "shoulder_right", "elbow_left", "elbow_right",
        "wrist_left", "wrist_right", "hand_left", "hand_right",
        "hip_left", "hip_right", "knee_left", "knee_right",
        "ankle_left", "ankle_right", "foot_left", "foot_right",
        "general"
    );
    private boolean enablePainBodyAreaRequired = true;
    private boolean enableModalitiesRequired = false;
}
```

---

## 6. Settings Service Interface (Runtime Config)

```java
public interface SystemSettingsService {
    // Generic
    <T> T get(String key, Class<T> type);
    <T> T getOrDefault(String key, Class<T> type, T defaultValue);
    void set(String key, Object value, String category, String description);
    
    // Typed convenience
    BigDecimal getTaxPercentage();
    BigDecimal getTravelRatePerKm();
    String getInvoicePrefix();
    String getClinicName();
    List<String> getAllowedModalities();
    List<String> getAllowedBodyParts();
    ClinicInfo getClinicInfo();
    
    // Bulk for frontend config endpoint
    Map<String, Object> getPublicSettings();  // Only is_public=true
    Map<String, Object> getAllSettingsByCategory(String category);
}

@Data
@Builder
public class ClinicInfo {
    private String name;
    private String tagline;
    private String address;
    private String phone;
    private String email;
    private String gstNumber;
    private String licenseNumber;
    private String logoUrl;
    private String footerNote;
    private String timezone;
}
```

---

## 7. Frontend Configuration Delivery

### 7.1 Runtime Config Endpoint
```
GET /api/v1/config/public
```
Returns only `is_public=true` settings for React app initialization (clinic name, date formats, feature flags, master lists for dropdowns).

### 7.2 Admin Config Management
```
GET    /api/v1/admin/settings              # All settings (paginated, filterable by category)
GET    /api/v1/admin/settings/{key}        # Single setting
PUT    /api/v1/admin/settings/{key}        # Update value
POST   /api/v1/admin/settings              # Create new
DELETE /api/v1/admin/settings/{key}        # Delete (soft)
```

---

## 8. Default Seed Data (Flyway Migration V2__seed_settings.sql)

```sql
INSERT INTO system_settings (setting_key, setting_value, setting_type, category, description, is_public) VALUES
-- Billing
('billing.tax_percentage', '18.0', 'number', 'billing', 'Default GST percentage', true),
('billing.travel_rate_per_km', '15.00', 'number', 'billing', 'Home visit travel charge per km', true),
('billing.min_travel_charge', '100.00', 'number', 'billing', 'Minimum travel fee', true),
('billing.invoice_prefix', 'INV', 'string', 'billing', 'Invoice number prefix', true),
('billing.payment_prefix', 'PAY', 'string', 'billing', 'Payment receipt prefix', true),
('billing.appointment_prefix', 'APT', 'string', 'billing', 'Appointment code prefix', true),
('billing.patient_uid_prefix', 'PHY', 'string', 'billing', 'Patient UID prefix', true),

-- Clinical
('clinical.default_session_duration_minutes', '45', 'number', 'clinical', 'Default appointment slot', true),
('clinical.default_consultation_fee', '500.00', 'number', 'clinical', 'Base clinic session fee', false),
('clinical.default_home_visit_fee', '800.00', 'number', 'clinical', 'Base home visit fee', false),
('clinical.modalities_master_list', '["IFT","TENS","Ultrasound","Dry Needling","Traction","Manual Therapy","Hot Pack","Cold Pack"]', 'json', 'clinical', 'Allowed modality codes', true),
('clinical.body_parts_master_list', '["cervical","thoracic","lumbar","shoulder_left","shoulder_right","knee_left","knee_right"]', 'json', 'clinical', 'Anatomical region codes', true),

-- Scheduling
('scheduling.clinic_start_time', '09:00', 'string', 'scheduling', 'Clinic opening time', true),
('scheduling.clinic_end_time', '20:00', 'string', 'scheduling', 'Clinic closing time', true),
('scheduling.max_advance_booking_days', '60', 'number', 'scheduling', 'Max advance booking window', true),

-- Clinic
('clinic.name', 'PhysioCare Rehabilitation Center', 'string', 'clinic', 'Clinic display name', true),
('clinic.timezone', 'Asia/Kolkata', 'string', 'clinic', 'Default timezone', true),

-- General
('general.date_format', 'dd-MM-yyyy', 'string', 'general', 'Display date format', true),
('general.time_format', 'HH:mm', 'string', 'general', 'Display time format', true),
('general.pagination_default_size', '20', 'number', 'general', 'Default page size', true);
```
