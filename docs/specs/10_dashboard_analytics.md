# PhysioCare - Role-Based Dashboards & Analytics Specification

> **Target Platform:** Spring Boot 4.x (Java 21+) + React 19 with TypeScript strict mode and Vite (Function components only)  
> **Source Platform:** Laravel 13.x (PHP 8.3)  
> **Database:** MySQL 8.0 / PostgreSQL 16 / Oracle 21c (Dialect-agnostic JPA + JPQL)  
> **Source Reference:** Laravel 13.x `DashboardController.php` + `dashboard.blade.php`

---

## 1. Module Overview

The dashboard is the primary landing page for all authenticated users. It provides **role-specific KPIs, actionable widgets, and real-time operational views** tailored to each user's responsibilities. The system supports **4 distinct dashboard profiles**:

| Role | Primary Focus | Data Access Level |
|------|---------------|-------------------|
| **Admin (Clinic Director)** | Full clinic oversight, financial health, therapist utilization | All data, all financials |
| **Therapist** | Clinical workload, patient outcomes, treatment planning | Own patients/sessions only, **NO financial data** |
| **Receptionist** | Front-desk operations, appointment queue, collections | Operational + billing (collections, invoices) |
| **Accountant** | Revenue recognition, aging receivables, tax compliance | Financial data only, no clinical details |

**Key Design Principles:**
- **Zero financial data exposure to Therapists** (enforced at API/DTO layer)
- **Real-time refresh** for appointment queue and collections
- **Chart.js visualizations** for trend analysis
- **Export capabilities** (PDF/Excel) for Accountant/Admin
- **Responsive design**: Mobile-first stat cards, desktop multi-column layout

---

## 2. API Endpoints

### 2.1 Dashboard Data Endpoints (Role-Aware)

```
GET  /api/v1/dashboard/summary              # Role-detected summary (all roles)
GET  /api/v1/dashboard/admin                # Admin KPIs + charts data
GET  /api/v1/dashboard/therapist            # Therapist clinical KPIs
GET  /api/v1/dashboard/receptionist         # Receptionist operational KPIs
GET  /api/v1/dashboard/accountant           # Accountant financial KPIs
```

### 2.2 Chart Data Endpoints

```
GET  /api/v1/dashboard/charts/revenue-trend?range=30d&interval=day
GET  /api/v1/dashboard/charts/patient-growth?range=90d&interval=week
GET  /api/v1/dashboard/charts/therapist-utilization?range=30d
GET  /api/v1/dashboard/charts/session-mix?range=30d
GET  /api/v1/dashboard/charts/vas-improvement?patientId={id}&range=90d
GET  /api/v1/dashboard/charts/aging-receivables?asOf={date}
GET  /api/v1/dashboard/charts/payment-method-mix?range=30d
GET  /api/v1/dashboard/charts/package-analytics?range=90d
```

### 2.3 Export Endpoints

```
GET  /api/v1/dashboard/export/admin-revenue?format=pdf&range=30d
GET  /api/v1/dashboard/export/aging-report?format=excel&asOf={date}
GET  /api/v1/dashboard/export/therapist-performance?format=pdf&range=30d
GET  /api/v1/dashboard/export/collection-report?format=excel&range=30d
```

### 2.4 Real-Time Widgets (WebSocket / SSE)

```
GET  /api/v1/dashboard/realtime/appointment-queue      # SSE stream
GET  /api/v1/dashboard/realtime/collection-counter     # SSE stream
```

---

## 3. DTOs (Data Transfer Objects)

### 3.1 Base Dashboard Response

```java
public sealed interface DashboardResponse permits 
    AdminDashboardDTO, TherapistDashboardDTO, ReceptionistDashboardDTO, AccountantDashboardDTO {
    
    String getRole();
    LocalDate getAsOfDate();
    Map<String, Object> getStats();           // Role-specific KPIs
    List<AppointmentSummaryDTO> getTodayAppointments();
    List<RecentSessionDTO> getRecentSessions();
    List<RecentInvoiceDTO> getRecentInvoices(); // Empty for Therapist
    List<WidgetData> getWidgets();            // Sidebar widgets
}

// Common sub-DTOs
record AppointmentSummaryDTO(
    Long id,
    String appointmentNo,
    String patientName,
    String patientUid,
    LocalTime startTime,
    LocalTime endTime,
    String serviceLocation,           // CLINIC / HOME_VISIT
    BigDecimal travelDistanceKm,
    BigDecimal travelCharge,
    String homeAddress,
    String homeLandmark,
    String status,                    // SCHEDULED, CHECKED_IN, IN_PROGRESS, COMPLETED, CANCELLED, NO_SHOW
    Integer tokenNumber,
    String therapistName,
    String serviceName
) {}

record RecentSessionDTO(
    Long id,
    Integer sessionNumber,
    String patientName,
    String patientUid,
    String therapistName,
    LocalDate sessionDate,
    Integer currentPainVas,           // 0-10, null if not recorded
    List<String> modalitiesUsed,      // JSON array: ["IFT", "Manual Therapy", "Ultrasound"]
    String billingType,               // PER_SESSION / PACKAGE_DEDUCTION
    String paymentStatus              // PAID / UNPAID / PACKAGE_COVERED
) {}

record RecentInvoiceDTO(
    Long id,
    String invoiceNo,
    String patientName,
    LocalDate invoiceDate,
    String billingModel,              // BILL_PER_SESSION / PACKAGE_UPFRONT / CONSULTATION_ONLY / CONSUMABLES
    BigDecimal totalAmount,
    String paymentStatus,             // PAID / PARTIAL / UNPAID
    BigDecimal balanceAmount
) {}
```

### 3.2 AdminDashboardDTO

```java
record AdminDashboardDTO(
    String role = "ADMIN",
    LocalDate asOfDate,
    
    // KPI Stats
    Long totalPatients,
    Long todayAppointments,
    Long todayClinicAppointments,
    Long todayHomeVisits,
    Long completedSessionsToday,
    BigDecimal totalRevenue,                  // All-time
    BigDecimal perSessionRevenue,             // Paid invoices with billing_model=BILL_PER_SESSION
    BigDecimal packageRevenue,                // Paid invoices with billing_model=PACKAGE_UPFRONT
    Long unpaidSessionsCount,                 // TreatmentSession billing_type=PER_SESSION, payment_status=UNPAID
    Long activeTherapists,
    
    // Chart Data References (ids for frontend to fetch)
    String revenueTrendChartId = "revenue-trend-30d",
    String patientGrowthChartId = "patient-growth-90d",
    String therapistUtilizationChartId = "therapist-utilization-30d",
    String sessionMixChartId = "session-mix-30d",
    String agingReceivablesChartId = "aging-receivables",
    
    List<AppointmentSummaryDTO> todayAppointments,
    List<RecentSessionDTO> recentSessions,
    List<RecentInvoiceDTO> recentInvoices,
    List<WidgetData> widgets
) implements DashboardResponse {}
```

### 3.3 TherapistDashboardDTO

```java
record TherapistDashboardDTO(
    String role = "THERAPIST",
    LocalDate asOfDate,
    
    // KPI Stats - CLINICAL ONLY, NO FINANCIALS
    Long myTodayAppointments,
    Long myClinicVisits,
    Long myHomeVisits,
    Long myCompletedSessions,               // All-time
    Long myActivePlans,
    Long myAssignedPatients,                // Distinct patients treated
    
    // Chart Data References
    String vasImprovementChartId = "vas-improvement-{patientId}",
    String mySessionTrendChartId = "therapist-session-trend-30d",
    String modalityUsageChartId = "therapist-modality-mix-30d",
    
    List<AppointmentSummaryDTO> todayAppointments,
    List<RecentSessionDTO> recentSessions,
    List<RecentInvoiceDTO> recentInvoices = List.of(),  // ALWAYS EMPTY
    List<WidgetData> widgets
) implements DashboardResponse {}
```

### 3.4 ReceptionistDashboardDTO

```java
record ReceptionistDashboardDTO(
    String role = "RECEPTIONIST",
    LocalDate asOfDate,
    
    // KPI Stats - OPERATIONAL + COLLECTIONS
    Long totalPatients,
    Long todayAppointments,
    Long todayClinicAppointments,
    Long todayHomeVisits,
    BigDecimal todayCollections,            // Payment.sum(amount) where payment_date = today
    Long pendingInvoicesCount,              // Invoice.payment_status != PAID
    BigDecimal unpaidBalanceTotal,          // Invoice.sum(balance_amount) where payment_status != PAID
    Long activeTherapists,
    
    // Chart Data References
    String collectionTrendChartId = "collection-trend-30d",
    String appointmentFillRateChartId = "appointment-fill-rate-30d",
    String paymentMethodMixChartId = "payment-method-mix-30d",
    String pendingFollowupsChartId = "pending-followups",
    
    List<AppointmentSummaryDTO> todayAppointments,
    List<RecentSessionDTO> recentSessions,
    List<RecentInvoiceDTO> recentInvoices,
    List<WidgetData> widgets
) implements DashboardResponse {}
```

### 3.5 AccountantDashboardDTO

```java
record AccountantDashboardDTO(
    String role = "ACCOUNTANT",
    LocalDate asOfDate,
    
    // KPI Stats - FINANCIAL ONLY
    BigDecimal totalRevenue,
    BigDecimal perSessionRevenue,
    BigDecimal packageRevenue,
    BigDecimal consultationRevenue,
    BigDecimal consumablesRevenue,
    BigDecimal taxCollected,                // Invoice.sum(tax_amount) where payment_status=PAID
    BigDecimal outstandingReceivables,      // Invoice.sum(balance_amount) where payment_status != PAID
    Long invoicesPaidCount,
    Long invoicesPartialCount,
    Long invoicesUnpaidCount,
    
    // Aging Buckets
    BigDecimal agingCurrent,                // 0-30 days
    BigDecimal aging31To60,
    BigDecimal aging61To90,
    BigDecimal aging90Plus,
    
    // Chart Data References
    String revenueRecognitionChartId = "revenue-recognition-90d",
    String agingReceivablesChartId = "aging-receivables-detailed",
    String gstLiabilityChartId = "gst-liability-monthly",
    String paymentMethodMixChartId = "payment-method-mix-90d",
    String packageVsSessionChartId = "package-vs-session-revenue-90d",
    
    List<AppointmentSummaryDTO> todayAppointments = List.of(),
    List<RecentSessionDTO> recentSessions = List.of(),
    List<RecentInvoiceDTO> recentInvoices,
    List<WidgetData> widgets
) implements DashboardResponse {}
```

### 3.6 WidgetData (Sidebar Widgets)

```java
record WidgetData(
    String widgetId,                        // e.g., "exercise-prescriptions", "billing-shortcuts", "equipment-status"
    String title,
    String type,                            // NAV_LINKS, EQUIPMENT_STATUS, QUICK_STATS, CHART_MINI
    List<WidgetAction> actions,
    Map<String, Object> data               // Type-specific payload
) {}

record WidgetAction(
    String label,
    String route,                           // Frontend route name
    String variant,                         // PRIMARY, SECONDARY, OUTLINE
    String icon                             // Lucide icon name
) {}
```

---

## 4. Role-Specific Dashboard Specifications

### 4.1 Admin (Clinic Director) Dashboard

#### 4.1.1 Stat Cards (4 Cards - Row 1)

| Card | Label | Value Source | Visual Treatment |
|------|-------|--------------|------------------|
| 1 | **Today's Visits** | `Appointment.count where appointment_date = today` | Primary metric, split Clinic/Home badges |
| 2 | **Total Patients** | `Patient.count where status = ACTIVE` | Secondary metric, shows active therapists count |
| 3 | **Revenue Collected** | `Payment.sum(amount) - ALL TIME` | Currency format ₹, breakdown: Per-Session / Packages |
| 4 | **Pay-Per-Session Dues** | `TreatmentSession.count where billing_type=PER_SESSION AND payment_status=UNPAID` | Amber alert if > 0, link to billing register |

#### 4.1.2 Main Content Area (2/3 width)

**Appointments & Home Visits Schedule Table**
- Columns: Time/Token, Patient (name + UID), Location badge, Status badge, Therapist, Service, Home address + landmark + travel fee (if home_visit), Action button
- Status badges: `SCHEDULED` (gray), `CHECKED_IN` (green), `IN_PROGRESS` (amber pulse), `COMPLETED` (green), `CANCELLED` (red), `NO_SHOW` (red)
- Action: "Record Session" button for Admin/Therapist roles (navigates to session create with patient_id + appointment_id)

**Recent Treatment Sessions Table**
- Columns: Patient (link), Therapist, Pain VAS (color-coded: 0-3 green, 4-6 amber, 7-10 red), Modalities Used, Billing Mode badge, View action
- VAS badge: Green (≤3), Amber (4-6), Red (≥7)

#### 4.1.3 Right Sidebar Widgets (1/3 width)

1. **Billing Desk Shortcuts** (NAV_LINKS)
   - "Billing Register & Receipts" → `/billing`
   - "Sell Treatment Package" → `/billing/create-package`

2. **Recent Invoices** (QUICK_STATS)
   - List of 5 latest invoices: Patient, Invoice No + Date, Billing Model badge, Amount, Payment Status badge
   - Link to full billing register

3. **Home Visit Portable Kits** (EQUIPMENT_STATUS)
   - Static list from equipment table where `is_portable=true`
   - Status: READY (green), IN_CLINIC (gray), ASSIGNED (amber)

#### 4.1.4 Chart Specifications (Admin)

| Chart ID | Type | Data Source | Configuration |
|----------|------|-------------|---------------|
| `revenue-trend-30d` | Line | Daily revenue (Payment) last 30 days | X: Date, Y: ₹, Two lines: Per-Session, Package |
| `patient-growth-90d` | Bar | New patients registered per week | X: Week, Y: Count, Stacked: Active/Inactive |
| `therapist-utilization-30d` | Heatmap | Therapist × Date grid | Cells: Session count, Color intensity = utilization |
| `session-mix-30d` | Doughnut | TreatmentSession billing_type distribution | Segments: PER_SESSION, PACKAGE_DEDUCTION |
| `aging-receivables` | Horizontal Bar | Invoice aging buckets | 4 bars: Current, 31-60, 61-90, 90+ days |

---

### 4.2 Therapist Dashboard

#### 4.2.1 Stat Cards (4 Cards - Row 1)

| Card | Label | Value Source | Visual Treatment |
|------|-------|--------------|------------------|
| 1 | **My Today's Visits** | `Appointment.count where therapist_id=me AND appointment_date=today` | Split Clinic/Home badges |
| 2 | **Active Treatment Plans** | `TreatmentPlan.count where therapist_id=me AND status=ACTIVE` | Protocol icon |
| 3 | **My Completed Sessions** | `TreatmentSession.count where therapist_id=me` | All-time counter |
| 4 | **Unique Patients Treated** | `TreatmentSession.distinct(patient_id).count where therapist_id=me` | Link to patient list |

#### 4.2.2 Main Content Area

**My Patient Schedule Today** (same table as Admin but therapist-filtered)
- No Therapist column (implicit)
- Shows only own appointments

**My Recent Clinical Sessions Table**
- Columns: Patient, Pain VAS, Modalities Used, Billing Mode, View
- **NO Therapist column** (self)

#### 4.2.3 Right Sidebar Widgets

1. **Clinical Prescriptions** (NAV_LINKS)
   - "Browse Exercise Library" → `/exercises`
   - "Log Session & VAS Outcome" → `/sessions/create`

2. **Home Visit Portable Kits** (EQUIPMENT_STATUS) - Same as Admin

#### 4.2.4 Chart Specifications (Therapist)

| Chart ID | Type | Data Source | Configuration |
|----------|------|-------------|---------------|
| `therapist-session-trend-30d` | Line | My sessions per day last 30 days | X: Date, Y: Count |
| `therapist-modality-mix-30d` | Doughnut | My modalities_used frequency | Segments: Top 6 modalities |
| `vas-improvement-{patientId}` | Line | Patient's VAS over sessions | X: Session#, Y: VAS 0-10, Trendline |

---

### 4.3 Receptionist Dashboard

#### 4.3.1 Stat Cards (4 Cards - Row 1)

| Card | Label | Value Source | Visual Treatment |
|------|-------|--------------|------------------|
| 1 | **Today's Schedule** | `Appointment.count where appointment_date=today` | Split Clinic/Home |
| 2 | **Total Patients** | `Patient.count where status=ACTIVE` | Shows active therapists count |
| 3 | **Today's Collections** | `Payment.sum(amount) where payment_date=today` | Currency ₹, "Settled via Cash/UPI/Card" |
| 4 | **Invoices Awaiting Payment** | `Invoice.count where payment_status != PAID` | Amber if > 0, shows Total Due ₹ |

#### 4.3.2 Main Content Area

**Appointments & Home Visits Schedule** (Full clinic view - all therapists)
- Includes Therapist column
- Action: "Manage Queue" for receptionist (navigates to appointments index)

**Recent Treatment Sessions Table** (All therapists)
- Includes Therapist column

#### 4.3.3 Right Sidebar Widgets

1. **Billing Desk Shortcuts** (NAV_LINKS) - Same as Admin
2. **Recent Invoices** (QUICK_STATS) - Same as Admin
3. **Home Visit Portable Kits** (EQUIPMENT_STATUS) - Same as Admin

#### 4.3.4 Chart Specifications (Receptionist)

| Chart ID | Type | Data Source | Configuration |
|----------|------|-------------|---------------|
| `collection-trend-30d` | Line | Daily collections last 30 days | X: Date, Y: ₹ |
| `appointment-fill-rate-30d` | Bar | Scheduled vs Capacity per day | X: Date, Y: %, Target line at 80% |
| `payment-method-mix-30d` | Doughnut | Payment.payment_method distribution | Segments: CASH, UPI, CARD, BANK_TRANSFER |
| `pending-followups` | Horizontal Bar | Patients needing follow-up | By therapist, count |

---

### 4.4 Accountant Dashboard

#### 4.4.1 Stat Cards (4 Cards - Row 1)

| Card | Label | Value Source | Visual Treatment |
|------|-------|--------------|------------------|
| 1 | **Revenue Collected** | `Payment.sum(amount) - ALL TIME` | Currency, breakdown Per-Session / Packages |
| 2 | **Outstanding Receivables** | `Invoice.sum(balance_amount) where payment_status != PAID` | Red alert, link to aging report |
| 3 | **Tax Collected (GST)** | `Invoice.sum(tax_amount) where payment_status = PAID` | Currency, "GST Liability" |
| 4 | **Payment Method Mix** | Top method by volume | Badge: "UPI 45%, Cash 30%, Card 20%, Transfer 5%" |

#### 4.4.2 Main Content Area

**Recent Invoices Table** (Primary view)
- Columns: Patient, Invoice No + Date, Billing Model, Total Amount, Payment Status, Balance
- Paginated, searchable, filterable by status/date range

**Aging Receivables Summary Table**
- Rows: Patient, Invoice No, Invoice Date, Due Date, Total, Paid, Balance, Aging Bucket
- Color-coded rows by aging bucket

#### 4.4.3 Right Sidebar Widgets

1. **Quick Export Actions** (NAV_LINKS)
   - "Export Aging Report (Excel)" → `/dashboard/export/aging-report?format=excel`
   - "Export Revenue Report (PDF)" → `/dashboard/export/admin-revenue?format=pdf`
   - "GST Return Summary" → `/reports/gst`

2. **Financial Alerts** (QUICK_STATS)
   - Overdue invoices > 90 days count
   - Partially paid invoices count
   - Credit notes pending approval

3. **Home Visit Portable Kits** (EQUIPMENT_STATUS) - Same as Admin

#### 4.4.4 Chart Specifications (Accountant)

| Chart ID | Type | Data Source | Configuration |
|----------|------|-------------|---------------|
| `revenue-recognition-90d` | Area | Daily recognized revenue | X: Date, Y: ₹, Stacked: Session, Package, Consultation, Consumables |
| `aging-receivables-detailed` | Stacked Bar | Invoice aging by patient | X: Patient (top 20), Y: ₹, Stacked: Current/31-60/61-90/90+ |
| `gst-liability-monthly` | Bar | Monthly tax collected | X: Month, Y: ₹, Grouped by tax_percentage |
| `payment-method-mix-90d` | Doughnut | Payment method distribution | Segments: CASH, UPI, CARD, BANK_TRANSFER |
| `package-vs-session-revenue-90d` | Line | Dual axis | X: Date, Y1: Session ₹, Y2: Package ₹ |

---

## 5. Chart.js Configurations

### 5.1 Common Chart Options

```javascript
const commonOptions = {
  responsive: true,
  maintainAspectRatio: false,
  plugins: {
    legend: {
      position: 'bottom',
      labels: { usePointStyle: true, padding: 16, font: { size: 11 } }
    },
    tooltip: {
      backgroundColor: '#1F2C1E',
      titleColor: '#FDFCF9',
      bodyColor: '#FDFCF9',
      borderColor: '#E6DFD3',
      borderWidth: 1,
      padding: 12,
      displayColors: true
    }
  },
  scales: {
    x: { grid: { display: false }, ticks: { color: '#6B7869', font: { size: 10 } } },
    y: { grid: { color: '#E6DFD3' }, ticks: { color: '#6B7869', font: { size: 10 }, callback: v => '₹' + v.toLocaleString() } }
  },
  interaction: { mode: 'index', intersect: false }
};
```

### 5.2 Color Palette (Brand Consistent)

```javascript
const chartColors = {
  primary: '#2D7D46',       // brand-600
  primaryLight: '#4BA65C',  // brand-500
  secondary: '#8B7D6B',     // ivory-600
  accent: '#D4A843',        // amber-600
  success: '#2D7D46',       // brand-600
  warning: '#D4A843',       // amber-600
  danger: '#C0392B',        // rose-600
  info: '#2D7D46',          // brand-600
  
  // Gradients for area charts
  gradientPrimary: (ctx) => {
    const grad = ctx.chart.ctx.createLinearGradient(0, 0, 0, 300);
    grad.addColorStop(0, 'rgba(45, 125, 70, 0.3)');
    grad.addColorStop(1, 'rgba(45, 125, 70, 0.02)');
    return grad;
  },
  
  // Categorical for doughnut/pie
  categorical: [
    '#2D7D46', '#4BA65C', '#8B7D6B', '#D4A843', 
    '#C0392B', '#3498DB', '#9B59B6', '#E67E22'
  ],
  
  // VAS specific
  vas: {
    low: '#2D7D46',      // 0-3
    medium: '#D4A843',   // 4-6
    high: '#C0392B'      // 7-10
  }
};
```

### 5.3 Specific Chart Configs

#### Revenue Trend (Line, Dual Series)

```javascript
{
  type: 'line',
  data: {
    labels: ['2026-11-01', '2026-11-02', ...],
    datasets: [
      { 
        label: 'Per-Session', 
        data: [15000, 18000, ...], 
        borderColor: chartColors.primary, 
        backgroundColor: chartColors.gradientPrimary,
        tension: 0.3, 
        fill: true 
      },
      { 
        label: 'Packages', 
        data: [25000, 22000, ...], 
        borderColor: chartColors.secondary, 
        backgroundColor: 'rgba(139, 125, 107, 0.1)',
        tension: 0.3, 
        fill: true 
      }
    ]
  },
  options: { ...commonOptions, plugins: { ...commonOptions.plugins, title: { display: true, text: 'Revenue Trend (30 Days)' } } }
}
```

#### Therapist Utilization Heatmap

```javascript
{
  type: 'matrix',
  data: {
    datasets: [{
      label: 'Sessions',
      data: [
        { x: '2026-11-01', y: 'Dr. Sharma', v: 8 },
        { x: '2026-11-01', y: 'Dr. Patel', v: 6 },
        ...
      ],
      width: ({ chart }) => (chart.chartArea || {}).width / 30 - 1,
      height: ({ chart }) => (chart.chartArea || {}).height / 5 - 1,
      backgroundColor: (ctx) => {
        const v = ctx.raw.v;
        if (v === 0) return '#E6DFD3';
        if (v <= 3) return 'rgba(45, 125, 70, 0.3)';
        if (v <= 6) return 'rgba(45, 125, 70, 0.6)';
        return 'rgba(45, 125, 70, 0.9)';
      }
    }]
  },
  options: {
    ...commonOptions,
    scales: {
      x: { type: 'time', time: { unit: 'day' }, ...commonOptions.scales.x },
      y: { type: 'category', reverse: true, ...commonOptions.scales.y }
    }
  }
}
```

#### VAS Improvement (Line, Per Patient)

```javascript
{
  type: 'line',
  data: {
    labels: [1, 2, 3, 4, 5, 6, 7, 8, 9, 10],
    datasets: [{
      label: 'VAS Score',
      data: [8, 7, 6, 5, 4, 3, 3, 2, 2, 1],
      borderColor: chartColors.primary,
      backgroundColor: 'rgba(45, 125, 70, 0.1)',
      tension: 0.2,
      fill: true,
      pointBackgroundColor: (ctx) => {
        const v = ctx.raw;
        return v <= 3 ? chartColors.vas.low : v <= 6 ? chartColors.vas.medium : chartColors.vas.high;
      }
    }]
  },
  options: {
    ...commonOptions,
    scales: {
      y: { ...commonOptions.scales.y, min: 0, max: 10, ticks: { stepSize: 1 } }
    },
    plugins: { 
      ...commonOptions.plugins,
      annotation: {
        annotations: {
          mild: { type: 'box', yMin: 0, yMax: 3, backgroundColor: 'rgba(45, 125, 70, 0.1)', borderWidth: 0 },
          moderate: { type: 'box', yMin: 4, yMax: 6, backgroundColor: 'rgba(212, 168, 67, 0.1)', borderWidth: 0 },
          severe: { type: 'box', yMin: 7, yMax: 10, backgroundColor: 'rgba(192, 57, 43, 0.1)', borderWidth: 0 }
        }
      }
    }
  }
}
```

---

## 6. Data Sources (SQL Views / Materialized Views)

### 6.1 Materialized Views for Dashboard Performance

```sql
-- Admin: Daily Revenue Summary (refresh every 15 min)
CREATE MATERIALIZED VIEW mv_daily_revenue AS
SELECT 
    DATE(payment_date) as revenue_date,
    SUM(CASE WHEN i.billing_model = 'bill_per_session' THEN p.amount ELSE 0 END) as per_session_revenue,
    SUM(CASE WHEN i.billing_model = 'package_upfront' THEN p.amount ELSE 0 END) as package_revenue,
    SUM(CASE WHEN i.billing_model = 'consultation_only' THEN p.amount ELSE 0 END) as consultation_revenue,
    SUM(CASE WHEN i.billing_model = 'consumables' THEN p.amount ELSE 0 END) as consumables_revenue,
    SUM(p.amount) as total_revenue,
    COUNT(DISTINCT p.invoice_id) as invoices_paid_count
FROM payments p
JOIN invoices i ON p.invoice_id = i.id
GROUP BY DATE(payment_date);

-- Admin/Therapist: Therapist Daily Utilization
CREATE MATERIALIZED VIEW mv_therapist_utilization AS
SELECT 
    ts.therapist_id,
    u.name as therapist_name,
    DATE(ts.session_date) as session_date,
    COUNT(*) as session_count,
    SUM(CASE WHEN ts.billing_type = 'per_session' THEN 1 ELSE 0 END) as per_session_count,
    SUM(CASE WHEN ts.billing_type = 'package_deduction' THEN 1 ELSE 0 END) as package_count,
    AVG(ts.current_pain_vas) as avg_vas
FROM treatment_sessions ts
JOIN users u ON ts.therapist_id = u.id
WHERE ts.session_date >= DATE_SUB(CURDATE(), INTERVAL 90 DAY)
GROUP BY ts.therapist_id, DATE(ts.session_date);

-- Accountant: Aging Receivables (refresh hourly)
CREATE MATERIALIZED VIEW mv_aging_receivables AS
SELECT 
    i.id as invoice_id,
    i.invoice_no,
    i.patient_id,
    p.patient_uid,
    CONCAT(p.first_name, ' ', COALESCE(p.last_name, '')) as patient_name,
    i.invoice_date,
    i.due_date,
    i.total_amount,
    i.paid_amount,
    i.balance_amount,
    i.payment_status,
    DATEDIFF(CURDATE(), COALESCE(i.due_date, i.invoice_date)) as days_overdue,
    CASE 
        WHEN DATEDIFF(CURDATE(), COALESCE(i.due_date, i.invoice_date)) <= 0 THEN 'CURRENT'
        WHEN DATEDIFF(CURDATE(), COALESCE(i.due_date, i.invoice_date)) <= 30 THEN '0-30'
        WHEN DATEDIFF(CURDATE(), COALESCE(i.due_date, i.invoice_date)) <= 60 THEN '31-60'
        WHEN DATEDIFF(CURDATE(), COALESCE(i.due_date, i.invoice_date)) <= 90 THEN '61-90'
        ELSE '90+'
    END as aging_bucket
FROM invoices i
JOIN patients p ON i.patient_id = p.id
WHERE i.payment_status != 'paid';

-- Receptionist: Appointment Fill Rate
CREATE MATERIALIZED VIEW mv_appointment_fill_rate AS
SELECT 
    DATE(a.appointment_date) as appt_date,
    COUNT(*) as scheduled_count,
    SUM(CASE WHEN a.service_location = 'clinic' THEN 1 ELSE 0 END) as clinic_count,
    SUM(CASE WHEN a.service_location = 'home_visit' THEN 1 ELSE 0 END) as home_visit_count,
    SUM(CASE WHEN a.status IN ('completed', 'checked_in', 'in_progress') THEN 1 ELSE 0 END) as utilized_count
FROM appointments a
WHERE a.appointment_date >= DATE_SUB(CURDATE(), INTERVAL 90 DAY)
GROUP BY DATE(a.appointment_date);
```

### 6.2 Spring Data JPA Projections (DTO Projections)

```java
// For AdminDashboardDTO stats - single query
@Query("""
    SELECT new com.physiocare.dto.dashboard.AdminStatsDTO(
        (SELECT COUNT(*) FROM Patient WHERE status = 'ACTIVE'),
        (SELECT COUNT(*) FROM Appointment WHERE appointmentDate = :today),
        (SELECT COUNT(*) FROM Appointment WHERE appointmentDate = :today AND serviceLocation = 'CLINIC'),
        (SELECT COUNT(*) FROM Appointment WHERE appointmentDate = :today AND serviceLocation = 'HOME_VISIT'),
        (SELECT COUNT(*) FROM TreatmentSession WHERE sessionDate = :today),
        (SELECT COALESCE(SUM(amount), 0) FROM Payment),
        (SELECT COALESCE(SUM(i.paidAmount), 0) FROM Invoice i WHERE i.billingModel = 'BILL_PER_SESSION' AND i.paymentStatus = 'PAID'),
        (SELECT COALESCE(SUM(i.paidAmount), 0) FROM Invoice i WHERE i.billingModel = 'PACKAGE_UPFRONT' AND i.paymentStatus = 'PAID'),
        (SELECT COUNT(*) FROM TreatmentSession WHERE billingType = 'PER_SESSION' AND paymentStatus = 'UNPAID'),
        (SELECT COUNT(*) FROM User WHERE role = 'THERAPIST' AND status = 'ACTIVE')
    )
""")
AdminStatsDTO getAdminStats(@Param("today") LocalDate today);

// Therapist stats
@Query("""
    SELECT new com.physiocare.dto.dashboard.TherapistStatsDTO(
        (SELECT COUNT(*) FROM Appointment WHERE therapistId = :therapistId AND appointmentDate = :today),
        (SELECT COUNT(*) FROM Appointment WHERE therapistId = :therapistId AND appointmentDate = :today AND serviceLocation = 'CLINIC'),
        (SELECT COUNT(*) FROM Appointment WHERE therapistId = :therapistId AND appointmentDate = :today AND serviceLocation = 'HOME_VISIT'),
        (SELECT COUNT(*) FROM TreatmentSession WHERE therapistId = :therapistId),
        (SELECT COUNT(*) FROM TreatmentPlan WHERE therapistId = :therapistId AND status = 'ACTIVE'),
        (SELECT COUNT(DISTINCT patientId) FROM TreatmentSession WHERE therapistId = :therapistId)
    )
""")
TherapistStatsDTO getTherapistStats(@Param("therapistId") Long therapistId, @Param("today") LocalDate today);
```

---

## 7. Permissions & RBAC Enforcement

### 7.1 Dashboard Data Access Matrix

| Data Element | Admin | Therapist | Receptionist | Accountant |
|-------------|-------|-----------|--------------|------------|
| Total Revenue (All-time) | ✅ | ❌ | ❌ | ✅ |
| Today's Collections | ✅ | ❌ | ✅ | ✅ |
| Per-Session vs Package Revenue | ✅ | ❌ | ❌ | ✅ |
| Unpaid Session Count | ✅ | ❌ | ✅ | ✅ |
| Outstanding Receivables | ✅ | ❌ | ✅ | ✅ |
| Tax/GST Collected | ✅ | ❌ | ❌ | ✅ |
| Aging Receivables Detail | ✅ | ❌ | ❌ | ✅ |
| Patient VAS Scores | ✅ | ✅ (own) | ✅ | ❌ |
| Therapist Utilization | ✅ | ❌ (own only) | ❌ | ❌ |
| Appointment Queue (All) | ✅ | ❌ (own only) | ✅ | ❌ |
| Invoice Details (Financial) | ✅ | ❌ | ✅ | ✅ |
| Exercise Prescriptions | ✅ | ✅ | ❌ | ❌ |
| Equipment Status | ✅ | ✅ | ✅ | ✅ |

### 7.2 Spring Security Method-Level Enforcement

```java
@RestController
@RequestMapping("/api/v1/dashboard")
public class DashboardController {
    
    @GetMapping("/summary")
    @PreAuthorize("hasAnyRole('ADMIN', 'THERAPIST', 'RECEPTIONIST', 'ACCOUNTANT')")
    public DashboardResponse getSummary(Authentication auth) {
        return dashboardService.getDashboardForRole(auth.getAuthorities());
    }
    
    @GetMapping("/admin")
    @PreAuthorize("hasRole('ADMIN')")
    public AdminDashboardDTO getAdminDashboard() { ... }
    
    @GetMapping("/therapist")
    @PreAuthorize("hasRole('THERAPIST')")
    public TherapistDashboardDTO getTherapistDashboard(Authentication auth) { 
        Long therapistId = getCurrentUserId(auth);
        return dashboardService.getTherapistDashboard(therapistId);
    }
    
    @GetMapping("/receptionist")
    @PreAuthorize("hasRole('RECEPTIONIST')")
    public ReceptionistDashboardDTO getReceptionistDashboard() { ... }
    
    @GetMapping("/accountant")
    @PreAuthorize("hasRole('ACCOUNTANT')")
    public AccountantDashboardDTO getAccountantDashboard() { ... }
    
    // Chart endpoints - role checked in service layer
    @GetMapping("/charts/revenue-trend")
    @PreAuthorize("hasAnyRole('ADMIN', 'ACCOUNTANT')")
    public ChartDataDTO getRevenueTrend(@RequestParam String range, @RequestParam String interval) { ... }
}
```

### 7.3 DTO-Level Field Masking

```java
// Therapist DTO - financial fields explicitly omitted
record TherapistDashboardDTO(...) implements DashboardResponse {
    // NO revenue fields, NO invoice fields, NO payment fields
    // recentInvoices is ALWAYS empty list
}

// Accountant DTO - clinical fields omitted
record AccountantDashboardDTO(...) implements DashboardResponse {
    // NO VAS scores, NO modality details, NO exercise data
    // todayAppointments and recentSessions are EMPTY lists
}
```

---

## 8. Frontend Components (React)

### 8.1 Component Hierarchy

```
DashboardPage (role-aware layout)
├── DashboardHeader (role badge, title, description, primary actions)
├── StatCardGrid (4 cards - role-specific)
├── MainContentArea (2/3 width)
│   ├── AppointmentScheduleTable (role-filtered)
│   └── RecentSessionsTable (role-filtered columns)
└── SidebarWidgets (1/3 width)
    ├── Widget: ClinicalPrescriptions (Therapist)
    ├── Widget: BillingShortcuts (Admin/Receptionist)
    ├── Widget: RecentInvoices (Admin/Receptionist/Accountant)
    ├── Widget: EquipmentStatus (All roles)
    ├── Widget: FinancialAlerts (Accountant)
    └── Widget: QuickExports (Accountant)
```

### 8.2 Key Components

#### StatCard Component

```tsx
interface StatCardProps {
  label: string;
  value: string | number;
  subValue?: string;
  icon: LucideIcon;
  iconBgColor: string;
  trend?: { value: number; label: string };  // e.g., "+12% vs last week"
  alert?: 'warning' | 'success' | 'danger';
  onClick?: () => void;
}

// Usage examples:
<StatCard 
  label="Today's Visits" 
  value={stats.todayAppointments}
  subValue={`${stats.todayClinicAppointments} Clinic • ${stats.todayHomeVisits} Home`}
  icon={Calendar}
  iconBgColor="bg-brand-50 text-brand-700"
/>

<StatCard 
  label="Pay-Per-Session Dues" 
  value={stats.unpaidSessionsCount}
  icon={AlertTriangle}
  iconBgColor="bg-amber-50 text-amber-700"
  alert={stats.unpaidSessionsCount > 0 ? 'warning' : 'success'}
  onClick={() => navigate('/billing?status=unpaid')}
/>
```

#### AppointmentScheduleTable Component

```tsx
interface AppointmentRow {
  id: string;
  appointmentNo: string;
  patientName: string;
  patientUid: string;
  startTime: string;
  endTime: string;
  serviceLocation: 'CLINIC' | 'HOME_VISIT';
  travelDistanceKm: number;
  travelCharge: number;
  homeAddress: string;
  homeLandmark: string;
  status: AppointmentStatus;
  tokenNumber?: number;
  therapistName: string;
  serviceName: string;
}

const statusBadges: Record<AppointmentStatus, { bg: string; text: string; label: string }> = {
  SCHEDULED: { bg: 'bg-ivory-200', text: 'text-[#4A5749]', label: 'Scheduled' },
  CHECKED_IN: { bg: 'bg-brand-50', text: 'text-brand-700', label: 'Checked In' },
  IN_PROGRESS: { bg: 'bg-amber-100', text: 'text-amber-800', label: 'In Treatment', animate: true },
  COMPLETED: { bg: 'bg-brand-100', text: 'text-brand-800', label: 'Completed' },
  CANCELLED: { bg: 'bg-rose-100', text: 'text-rose-800', label: 'Cancelled' },
  NO_SHOW: { bg: 'bg-rose-100', text: 'text-rose-800', label: 'No Show' }
};
```

#### VAS Pain Score Badge

```tsx
const VASBadge: React.FC<{ score: number | null }> = ({ score }) => {
  if (score === null) return <span className="text-[#8A7D69]">—</span>;
  
  const variants = [
    { max: 3, bg: 'bg-brand-100', text: 'text-brand-800' },
    { max: 6, bg: 'bg-amber-100', text: 'text-amber-800' },
    { max: 10, bg: 'bg-rose-100', text: 'text-rose-800' }
  ];
  
  const variant = variants.find(v => score <= v.max)!;
  
  return (
    <span className={`inline-flex items-center px-2 py-0.5 rounded font-bold ${variant.bg} ${variant.text}`}>
      {score}/10
    </span>
  );
};
```

#### Chart Wrapper Component

```tsx
interface ChartWrapperProps {
  chartId: string;
  title: string;
  type: 'line' | 'bar' | 'doughnut' | 'heatmap' | 'area';
  data: ChartData;
  options?: ChartOptions;
  height?: number;
  className?: string;
}

const ChartWrapper: React.FC<ChartWrapperProps> = ({ 
  chartId, title, type, data, options, height = 300 
}) => {
  const chartRef = useRef<HTMLCanvasElement>(null);
  const [chartInstance, setChartInstance] = useState<Chart | null>(null);
  
  useEffect(() => {
    if (chartRef.current && data) {
      const ctx = chartRef.current.getContext('2d')!;
      if (chartInstance) chartInstance.destroy();
      
      const newChart = new Chart(ctx, {
        type,
        data,
        options: { 
          ...getCommonOptions(type),
          ...options,
          plugins: { ...getCommonOptions(type).plugins, title: { display: true, text: title } }
        }
      });
      setChartInstance(newChart);
    }
    return () => chartInstance?.destroy();
  }, [data, type, chartId]);
  
  return (
    <div className="bg-white rounded-xl border border-[#E6DFD3] p-4" style={{ height }}>
      <canvas ref={chartRef} id={chartId} />
    </div>
  );
};
```

### 8.3 Real-Time Updates (SSE)

```tsx
// hooks/useRealtimeDashboard.ts
export function useRealtimeDashboard(role: UserRole) {
  const [appointmentQueue, setAppointmentQueue] = useState<AppointmentRow[]>([]);
  const [collectionCounter, setCollectionCounter] = useState<number>(0);
  
  useEffect(() => {
    const eventSource = new EventSource(`/api/v1/dashboard/realtime/appointment-queue`);
    eventSource.onmessage = (event) => {
      const data = JSON.parse(event.data);
      setAppointmentQueue(data.appointments);
    };
    
    if (role === 'RECEPTIONIST' || role === 'ADMIN') {
      const collectionSource = new EventSource(`/api/v1/dashboard/realtime/collection-counter`);
      collectionSource.onmessage = (event) => {
        setCollectionCounter(JSON.parse(event.data).todayCollections);
      };
      return () => { eventSource.close(); collectionSource.close(); };
    }
    return () => eventSource.close();
  }, [role]);
  
  return { appointmentQueue, collectionCounter };
}
```

---

## 9. Search & Filter Specifications

### 9.1 Dashboard-Level Filters (Persisted in URL)

```
# Admin/Accountant
?dateRange=30d&therapistId=all&serviceType=all&location=all

# Therapist
?dateRange=30d&patientId=all

# Receptionist
?dateRange=7d&status=all&therapistId=all&location=all
```

### 9.2 Chart Data Filters (API Parameters)

| Chart | Parameters |
|-------|------------|
| Revenue Trend | `range=7d|30d|90d|1y`, `interval=day|week|month` |
| Patient Growth | `range=30d|90d|1y`, `interval=week|month` |
| Therapist Utilization | `range=7d|30d|90d`, `therapistId=all|{id}` |
| VAS Improvement | `patientId={id}`, `range=30d|90d|all` |
| Aging Receivables | `asOf={date}`, `bucketSize=30|60|90` |
| Payment Method Mix | `range=30d|90d|1y` |

---

## 10. Integration Events

| Event | Publisher | Consumers | Payload |
|-------|-----------|-----------|---------|
| `DashboardRefreshed` | DashboardController (on GET) | Audit Log | `{ userId, role, timestamp, dataHash }` |
| `KPIThresholdBreached` | Scheduler (every 15 min) | Notification Service | `{ kpi: 'UNPAID_SESSIONS', value: 47, threshold: 20, severity: 'WARNING' }` |
| `RevenueTargetAchieved` | Scheduler (daily) | Notification Service | `{ target: 500000, actual: 523000, period: '2026-11' }` |
| `AgingAlertTriggered` | Scheduler (daily) | Accountant Email/In-app | `{ invoicesOver90Days: 12, totalAmount: 45000 }` |

---

## 11. Data Migration Notes (Laravel → Spring Boot)

### 11.1 Query Translations

| Laravel Eloquent | Spring Data JPA |
|------------------|-----------------|
| `Payment::whereDate('payment_date', $today)->sum('amount')` | `@Query("SELECT COALESCE(SUM(p.amount), 0) FROM Payment p WHERE DATE(p.paymentDate) = :today")` |
| `Invoice::where('payment_status', '!=', 'paid')->sum('balance_amount')` | `@Query("SELECT COALESCE(SUM(i.balanceAmount), 0) FROM Invoice i WHERE i.paymentStatus != 'PAID'")` |
| `TreatmentSession::where('therapist_id', $id)->distinct('patient_id')->count()` | `@Query("SELECT COUNT(DISTINCT ts.patientId) FROM TreatmentSession ts WHERE ts.therapistId = :id")` |
| `Appointment::with(['patient', 'therapist', 'service'])->whereDate(...)->orderBy('start_time')->get()` | `EntityGraph` + `Pageable` + `Sort.by("startTime")` |

### 11.2 Materialized View Refresh Strategy

```java
@Scheduled(fixedRate = 900000) // 15 minutes
@Transactional
public void refreshDashboardViews() {
    jdbcTemplate.execute("REFRESH MATERIALIZED VIEW CONCURRENTLY mv_daily_revenue");
    jdbcTemplate.execute("REFRESH MATERIALIZED VIEW CONCURRENTLY mv_therapist_utilization");
    jdbcTemplate.execute("REFRESH MATERIALIZED VIEW CONCURRENTLY mv_aging_receivables");
    jdbcTemplate.execute("REFRESH MATERIALIZED VIEW CONCURRENTLY mv_appointment_fill_rate");
}
```

---

## 12. Audit & Compliance

### 12.1 Dashboard Access Logging

```java
@Entity
@Table(name = "dashboard_access_logs")
public class DashboardAccessLog {
    @Id @GeneratedValue Long id;
    Long userId;
    String role;
    String dashboardType;     // ADMIN, THERAPIST, RECEPTIONIST, ACCOUNTANT
    String endpoint;          // /api/v1/dashboard/admin, etc.
    String ipAddress;
    String userAgent;
    LocalDateTime accessedAt;
    Boolean dataExported;     // true if export endpoint hit
    String exportFormat;      // PDF, EXCEL
}
```

### 12.2 Financial Data Access Audit (Accountant/Admin only)

- Every `/api/v1/dashboard/accountant` and `/api/v1/dashboard/admin` call logs:
  - Which financial KPIs were accessed
  - Whether export was triggered
  - Time spent on page (via frontend heartbeat)
- Immutable log entries (append-only table)

---

## 13. Acceptance Criteria

### 13.1 Functional

- [ ] Admin sees all 4 stat cards with correct calculations
- [ ] Therapist sees **zero financial data** (revenue, collections, invoices)
- [ ] Receptionist sees today's collections + pending invoices
- [ ] Accountant sees aging receivables + GST + revenue recognition
- [ ] Appointment table shows correct status badges and home visit details
- [ ] VAS score badges color-code correctly (Green ≤3, Amber 4-6, Red ≥7)
- [ ] Charts render with correct data and brand colors
- [ ] Export buttons generate valid PDF/Excel files
- [ ] Real-time queue updates via SSE within 5 seconds

### 13.2 Security

- [ ] Therapist API calls return 403 for `/admin`, `/accountant`, `/charts/revenue-trend`
- [ ] DTO field masking verified: Therapist DTO has no financial fields
- [ ] Dashboard access logged for all roles
- [ ] Export actions audited with user, timestamp, format

### 13.3 Performance

- [ ] Dashboard summary loads < 500ms (materialized views)
- [ ] Chart data endpoints < 300ms
- [ ] SSE connection stable, auto-reconnect on disconnect
- [ ] Mobile responsive: stat cards stack, tables horizontal scroll

---

## 14. Future Enhancements (Post-MVP)

1. **Patient Portal Dashboard** - Patient-facing view with exercise adherence, upcoming appointments, VAS history
2. **Predictive Analytics** - No-show prediction, package renewal likelihood, revenue forecasting
3. **Custom Dashboard Builder** - Admin can create custom KPI widgets
4. **Mobile PWA** - Offline-capable therapist dashboard for home visits
5. **Integration with WhatsApp/Email** - Automated KPI alerts to clinic director