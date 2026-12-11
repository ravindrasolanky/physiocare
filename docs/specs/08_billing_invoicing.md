# PhysioCare - Billing & Invoicing Module Specification

> **Target Platform:** Spring Boot 4.x (Java 21+) + React 19 with TypeScript strict mode and Vite (Function components only)  
> **Source Platform:** Laravel 13.x (PHP 8.3)  
> **Database:** MySQL 8.0 / PostgreSQL 16 / Oracle 21c (Dialect-agnostic JPA + JPQL)  
> **Source Reference:** Laravel `Invoice`, `Payment`, `PatientPackage`, `Package`, `Service` Models; `BillingController`, `TreatmentSessionController`  
> **Core Entities:** `invoices`, `payments`, `patient_packages`, `packages`, `services` tables

---

## 1. Module Overview

The Billing & Invoicing module is the **financial core** of PhysioCare, implementing a **Dual Billing Engine** that handles two distinct revenue models:

| Billing Model | Trigger | Flow | Invoice Type |
| :--- | :--- | :--- | :--- |
| **Pay-Per-Session** (`bill_per_session`) | Treatment Session completed without active package | Session → Invoice (INV-YYYYMMDD-NNN) → Payment Collection | Per-session invoice |
| **Package Upfront** (`package_upfront`) | Patient purchases prepaid bundle | Package Sale → Invoice (paid) → PatientPackage created | Package purchase invoice |
| **Package Deduction** (`package_deduction`) | Treatment Session using active package | Session → Package Session Deducted (atomic) → No invoice | No invoice (covered) |

### Key Design Principles

1. **Invoice Immutability:** Once created, invoices are **append-only**. Payments add to `paid_amount`; balance recalculates. No line-item edits.
2. **Package Atomicity:** `patient_packages.used_sessions` increment uses **pessimistic locking** (`SELECT ... FOR UPDATE`) to prevent overselling.
3. **Sequential Numbering:** Daily sequences for Invoice (`INV-YYYYMMDD-NNN`), Payment (`PAY-YYYYMMDD-NNN`), Appointment (`APT-YYYYMMDD-NNN`).
4. **Database Independence:** All queries via Spring Data JPA / JPQL / Criteria API. No native SQL. Dialect handled by Hibernate.

---

## 2. API Endpoints

### 2.1 Invoice Management

| Method | Endpoint | Description | Roles | Response |
| :--- | :--- | :--- | :--- | :--- |
| `GET` | `/api/v1/invoices` | Paginated, filterable invoice list | ADMIN, ACCOUNTANT, RECEPTIONIST | `Page<InvoiceListDTO>` |
| `GET` | `/api/v1/invoices/{id}` | Full invoice detail with payments | ADMIN, ACCOUNTANT, RECEPTIONIST | `InvoiceDetailDTO` |
| `POST` | `/api/v1/invoices/per-session` | Generate per-session invoice (from session) | ADMIN, RECEPTIONIST | `InvoiceDetailDTO` |
| `POST` | `/api/v1/invoices/package-purchase` | Create package purchase invoice + PatientPackage | ADMIN, RECEPTIONIST | `PackagePurchaseResultDTO` |
| `PATCH` | `/api/v1/invoices/{id}/void` | Void invoice (Admin only, audit logged) | ADMIN | `InvoiceDetailDTO` |
| `GET` | `/api/v1/invoices/aging-report` | Aging buckets (0-30, 31-60, 61-90, 90+) | ADMIN, ACCOUNTANT | `AgingReportDTO` |
| `GET` | `/api/v1/invoices/export` | Export filtered invoices (CSV/Excel/PDF) | ADMIN, ACCOUNTANT | File download |

### 2.2 Payment Collection

| Method | Endpoint | Description | Roles | Response |
| :--- | :--- | :--- | :--- | :--- |
| `GET` | `/api/v1/payments` | Paginated payment history | ADMIN, ACCOUNTANT, RECEPTIONIST | `Page<PaymentDTO>` |
| `POST` | `/api/v1/invoices/{invoiceId}/payments` | Record payment against invoice | ADMIN, RECEPTIONIST | `PaymentDTO` |
| `POST` | `/api/v1/payments/bulk` | Bulk payment entry (end-of-day) | ADMIN, RECEPTIONIST | `BulkPaymentResultDTO` |
| `GET` | `/api/v1/payments/{id}/receipt` | Generate payment receipt (PAY-YYYYMMDD-NNN) | ADMIN, RECEPTIONIST | PDF/HTML |
| `DELETE` | `/api/v1/payments/{id}` | Reverse payment (Admin only, audit) | ADMIN | `204 No Content` |

### 2.3 Package Management

| Method | Endpoint | Description | Roles | Response |
| :--- | :--- | :--- | :--- | :--- |
| `GET` | `/api/v1/packages` | Active package definitions (catalog) | ADMIN, RECEPTIONIST, THERAPIST | `List<PackageDTO>` |
| `POST` | `/api/v1/packages` | Create package definition | ADMIN | `PackageDTO` |
| `PUT` | `/api/v1/packages/{id}` | Update package definition | ADMIN | `PackageDTO` |
| `GET` | `/api/v1/patients/{patientId}/packages` | Patient's purchased packages | ADMIN, THERAPIST, RECEPTIONIST | `List<PatientPackageDTO>` |
| `POST` | `/api/v1/patients/{patientId}/packages` | Purchase new package (triggers invoice) | ADMIN, RECEPTIONIST | `PackagePurchaseResultDTO` |
| `PATCH` | `/api/v1/patient-packages/{id}/extend` | Extend expiry date | ADMIN | `PatientPackageDTO` |
| `PATCH` | `/api/v1/patient-packages/{id}/cancel` | Cancel unused package (pro-rata refund) | ADMIN | `CancellationResultDTO` |

### 2.4 Credit Notes & Refunds

| Method | Endpoint | Description | Roles | Response |
| :--- | :--- | :--- | :--- | :--- |
| `POST` | `/api/v1/credit-notes` | Issue credit note (void/adjust invoice) | ADMIN | `CreditNoteDTO` |
| `GET` | `/api/v1/credit-notes` | List credit notes | ADMIN, ACCOUNTANT | `Page<CreditNoteDTO>` |
| `POST` | `/api/v1/refunds` | Process refund (cash/UPI/card reversal) | ADMIN | `RefundResultDTO` |

---

## 3. Data Transfer Objects (DTOs)

### 3.1 InvoiceListDTO (List View - Role-Projected)
```json
{
  "id": 123,
  "invoiceNo": "INV-20261210-001",
  "billingModel": "BILL_PER_SESSION",
  "patient": {
    "id": 42,
    "patientUid": "PHY-2026-0042",
    "fullName": "Rajesh Kumar"
  },
  "invoiceDate": "2026-12-10",
  "dueDate": "2026-12-24",
  "serviceAmount": "600.00",
  "travelCharge": "250.00",
  "consumablesAmount": "50.00",
  "discountAmount": "0.00",
  "taxAmount": "162.00",
  "totalAmount": "1062.00",
  "paidAmount": "500.00",
  "balanceAmount": "562.00",
  "paymentStatus": "PARTIAL",
  "appointmentCode": "APT-20261210-005",
  "createdAt": "2026-12-10T14:30:00Z"
}
```

**Role Projection:**
- **THERAPIST:** Excludes `serviceAmount`, `travelCharge`, `consumablesAmount`, `discountAmount`, `taxAmount`, `totalAmount`, `paidAmount`, `balanceAmount`, `paymentStatus` (receives `null` or omitted)
- **ACCOUNTANT/ADMIN/RECEPTIONIST:** Full financial data

### 3.2 InvoiceDetailDTO (Full Detail)
```json
{
  "id": 123,
  "invoiceNo": "INV-20261210-001",
  "billingModel": "BILL_PER_SESSION",
  "patient": { "id": 42, "patientUid": "PHY-2026-0042", "fullName": "Rajesh Kumar", "phone": "9876543210" },
  "appointment": { "id": 88, "appointmentNo": "APT-20261210-005", "serviceName": "Physiotherapy Session" },
  "treatmentSession": { "id": 101, "sessionNumber": 3, "sessionDate": "2026-12-10" },
  "patientPackage": { "id": 15, "packageName": "12 Session Package", "remainingSessions": 8 },
  "serviceAmount": "600.00",
  "travelCharge": "250.00",
  "consumablesAmount": "50.00",
  "subtotal": "900.00",
  "discountAmount": "0.00",
  "taxPercentage": "18.00",
  "taxAmount": "162.00",
  "totalAmount": "1062.00",
  "paidAmount": "500.00",
  "balanceAmount": "562.00",
  "paymentStatus": "PARTIAL",
  "invoiceDate": "2026-12-10",
  "dueDate": "2026-12-24",
  "notes": "Per Session Billing for Session #3 (Home Visit)",
  "payments": [
    {
      "id": 55,
      "paymentNo": "PAY-20261210-003",
      "amount": "500.00",
      "paymentMethod": "UPI",
      "transactionReference": "UPI123456789",
      "paymentDate": "2026-12-10T15:45:00Z",
      "receivedBy": { "id": 3, "name": "Receptionist A" },
      "notes": "Partial payment"
    }
  ],
  "createdAt": "2026-12-10T14:30:00Z",
  "updatedAt": "2026-12-10T15:45:00Z"
}
```

### 3.3 Create Per-Session Invoice Request
```json
POST /api/v1/invoices/per-session
{
  "treatmentSessionId": 101,
  "serviceAmount": "600.00",
  "travelCharge": "250.00",
  "consumablesAmount": "50.00",
  "discountAmount": "0.00",
  "taxPercentage": "18.00",
  "notes": "Home visit session"
}
```

### 3.4 Package Purchase Request
```json
POST /api/v1/invoices/package-purchase
{
  "patientId": 42,
  "packageId": 5,
  "discountAmount": "500.00",
  "paymentMethod": "UPI",
  "transactionReference": "UPI987654321",
  "notes": "New patient discount applied"
}
```

### 3.5 PackagePurchaseResultDTO
```json
{
  "invoice": { ...InvoiceDetailDTO (billingModel: PACKAGE_UPFRONT)... },
  "patientPackage": {
    "id": 15,
    "patientId": 42,
    "packageId": 5,
    "packageName": "12 Session Package",
    "totalSessions": 12,
    "usedSessions": 0,
    "remainingSessions": 12,
    "purchaseDate": "2026-12-10",
    "expiryDate": "2027-02-08",
    "pricePaid": "6700.00",
    "status": "ACTIVE"
  },
  "payment": {
    "id": 56,
    "paymentNo": "PAY-20261210-004",
    "amount": "6700.00",
    "paymentMethod": "UPI",
    "paymentDate": "2026-12-10T14:35:00Z"
  }
}
```

### 3.6 PaymentDTO
```json
{
  "id": 55,
  "paymentNo": "PAY-20261210-003",
  "invoiceId": 123,
  "invoiceNo": "INV-20261210-001",
  "patientId": 42,
  "patientName": "Rajesh Kumar",
  "amount": "500.00",
  "paymentMethod": "UPI",
  "transactionReference": "UPI123456789",
  "paymentDate": "2026-12-10T15:45:00Z",
  "receivedBy": { "id": 3, "name": "Receptionist A" },
  "notes": "Partial payment"
}
```

### 3.7 PatientPackageDTO
```json
{
  "id": 15,
  "patientId": 42,
  "patientName": "Rajesh Kumar",
  "packageId": 5,
  "packageName": "12 Session Package",
  "totalSessions": 12,
  "usedSessions": 4,
  "remainingSessions": 8,
  "purchaseDate": "2026-11-15",
  "expiryDate": "2027-01-14",
  "pricePaid": "7200.00",
  "status": "ACTIVE",
  "isExhausted": false,
  "isExpired": false,
  "sourceInvoiceId": 98,
  "sourceInvoiceNo": "INV-20261115-002"
}
```

### 3.8 PackageDTO (Catalog)
```json
{
  "id": 5,
  "name": "12 Session Package",
  "description": "12 physiotherapy sessions valid for 60 days",
  "serviceId": 1,
  "serviceName": "Physiotherapy Session",
  "totalSessions": 12,
  "price": "7200.00",
  "validityDays": 60,
  "effectivePerSession": "600.00",
  "isActive": true
}
```

### 3.9 AgingReportDTO
```json
{
  "asOfDate": "2026-12-10",
  "buckets": [
    { "bucket": "CURRENT", "daysRange": "0-30", "invoiceCount": 15, "totalOutstanding": "45000.00" },
    { "bucket": "OVERDUE_30", "daysRange": "31-60", "invoiceCount": 8, "totalOutstanding": "28000.00" },
    { "bucket": "OVERDUE_60", "daysRange": "61-90", "invoiceCount": 3, "totalOutstanding": "12000.00" },
    { "bucket": "OVERDUE_90", "daysRange": "90+", "invoiceCount": 2, "totalOutstanding": "8500.00" }
  ],
  "totalOutstanding": "93500.00",
  "totalInvoices": 28
}
```

### 3.10 CreditNoteDTO
```json
{
  "id": 7,
  "creditNoteNo": "CN-20261210-001",
  "originalInvoiceId": 123,
  "originalInvoiceNo": "INV-20261210-001",
  "patientId": 42,
  "reason": "Session cancelled - package session restored",
  "amount": "600.00",
  "type": "PACKAGE_SESSION_RESTORED",
  "status": "ISSUED",
  "issuedBy": { "id": 1, "name": "Admin User" },
  "issuedAt": "2026-12-10T16:00:00Z",
  "appliedToInvoiceId": null,
  "refundId": null
}
```

---

## 4. Business Rules & Validation

### 4.1 Invoice Number Generation (Daily Sequence)
```
Format: INV-YYYYMMDD-NNN (e.g., INV-20261210-001)
Logic: 
  count = SELECT COUNT(*) FROM invoices WHERE DATE(invoice_date) = CURRENT_DATE FOR UPDATE
  next = count + 1
  invoiceNo = String.format("INV-%s-%03d", date.format("yyyyMMdd"), next)

Concurrency: Table-level lock or dedicated sequence table with row lock
```
**Spring Implementation:**
```java
@Transactional
public String generateNextInvoiceNumber(LocalDate invoiceDate) {
    // Database-agnostic: Use sequence table with pessimistic lock
    InvoiceSequence seq = sequenceRepository.findByIdWithLock(invoiceDate)
        .orElseGet(() -> sequenceRepository.save(new InvoiceSequence(invoiceDate, 0)));
    seq.setCounter(seq.getCounter() + 1);
    sequenceRepository.save(seq);
    return String.format("INV-%s-%03d", invoiceDate.format(DateTimeFormatter.BASIC_ISO_DATE), seq.getCounter());
}
```

### 4.2 Payment Number Generation
```
Format: PAY-YYYYMMDD-NNN (e.g., PAY-20261210-001)
Same daily sequence logic as invoices, separate sequence table: payment_sequences
```

### 4.3 Tax Calculation (GST)
```
taxAmount = (serviceAmount + travelCharge + consumablesAmount - discountAmount) × (taxPercentage / 100)
totalAmount = subtotal + taxAmount
balanceAmount = totalAmount - paidAmount
```
- `taxPercentage` sourced from `Service.tax_percentage` or Global Setting `billing.default_tax_percentage` (default 18%)
- Tax computed at invoice creation; stored for audit (rate may change)

### 4.4 Payment Allocation Rules
1. **FIFO:** Payments applied to oldest unpaid/partial invoices first (optional auto-allocation)
2. **Manual:** Receptionist selects specific invoice
3. **Overpayment:** Not allowed (`amount <= balance_amount` validated)
4. **Status Transition:**
   - `paid_amount = 0` → `UNPAID`
   - `0 < paid_amount < total_amount` → `PARTIAL`
   - `paid_amount >= total_amount` → `PAID` (balance = 0)

### 4.5 Package Purchase Flow (Atomic Transaction)
```java
@Transactional
public PackagePurchaseResult purchasePackage(PackagePurchaseRequest req) {
    // 1. Lock package definition
    Package pkg = packageRepository.findByIdWithLock(req.getPackageId()).orElseThrow();
    
    // 2. Calculate pricing
    BigDecimal discount = req.getDiscountAmount() != null ? req.getDiscountAmount() : BigDecimal.ZERO;
    BigDecimal total = pkg.getPrice().subtract(discount);
    if (total.compareTo(BigDecimal.ZERO) < 0) total = BigDecimal.ZERO;
    
    // 3. Create PatientPackage (status ACTIVE)
    LocalDate purchaseDate = LocalDate.now();
    LocalDate expiryDate = purchaseDate.plusDays(pkg.getValidityDays());
    
    PatientPackage patientPkg = PatientPackage.builder()
        .patientId(req.getPatientId())
        .packageId(pkg.getId())
        .totalSessions(pkg.getTotalSessions())
        .usedSessions(0)
        .purchaseDate(purchaseDate)
        .expiryDate(expiryDate)
        .pricePaid(total)
        .status(PackageStatus.ACTIVE)
        .build();
    patientPackageRepository.save(patientPkg);
    
    // 4. Create Invoice (PACKAGE_UPFRONT, paid)
    String invoiceNo = invoiceNumberGenerator.generateNext(purchaseDate);
    Invoice invoice = Invoice.builder()
        .invoiceNo(invoiceNo)
        .patientId(req.getPatientId())
        .billingModel(BillingModel.PACKAGE_UPFRONT)
        .patientPackageId(patientPkg.getId())
        .serviceAmount(pkg.getPrice())
        .discountAmount(discount)
        .taxPercentage(globalSettings.getDefaultTaxPercentage())
        .taxAmount(BigDecimal.ZERO) // Package typically tax-inclusive or exempt
        .totalAmount(total)
        .paidAmount(total)
        .balanceAmount(BigDecimal.ZERO)
        .paymentStatus(PaymentStatus.PAID)
        .invoiceDate(purchaseDate)
        .notes("Purchased " + pkg.getName() + " (" + pkg.getTotalSessions() + " sessions)")
        .build();
    invoiceRepository.save(invoice);
    
    // 5. Link back
    patientPkg.setInvoiceId(invoice.getId());
    patientPackageRepository.save(patientPkg);
    
    // 6. Create Payment Receipt
    String paymentNo = paymentNumberGenerator.generateNext(LocalDate.now());
    Payment payment = Payment.builder()
        .paymentNo(paymentNo)
        .invoiceId(invoice.getId())
        .patientId(req.getPatientId())
        .amount(total)
        .paymentMethod(req.getPaymentMethod())
        .transactionReference(req.getTransactionReference())
        .paymentDate(LocalDateTime.now())
        .receivedBy(currentUserId())
        .notes("Upfront package payment for " + pkg.getName())
        .build();
    paymentRepository.save(payment);
    
    return PackagePurchaseResult.builder()
        .invoice(invoice)
        .patientPackage(patientPkg)
        .payment(payment)
        .build();
}
```

### 4.6 Package Session Deduction (Critical - Pessimistic Locking)
```java
@Transactional
@Lock(LockModeType.PESSIMISTIC_WRITE)
public SessionBillingResult deductPackageSession(Long patientPackageId, Long sessionId) {
    // 1. Lock the PatientPackage row
    PatientPackage pkg = patientPackageRepository.findByIdWithLock(patientPackageId)
        .orElseThrow(() -> new EntityNotFoundException("PatientPackage not found: " + patientPackageId));
    
    // 2. Validate
    if (pkg.getStatus() != PackageStatus.ACTIVE) {
        throw new InvalidPackageStateException("Package not active: " + pkg.getStatus());
    }
    if (pkg.isExpired()) {
        throw new PackageExpiredException("Package expired on " + pkg.getExpiryDate());
    }
    if (pkg.getUsedSessions() >= pkg.getTotalSessions()) {
        throw new PackageExhaustedException("No sessions remaining");
    }
    
    // 3. Deduct
    pkg.setUsedSessions(pkg.getUsedSessions() + 1);
    if (pkg.getUsedSessions() >= pkg.getTotalSessions()) {
        pkg.setStatus(PackageStatus.EXHAUSTED);
    }
    patientPackageRepository.save(pkg);
    
    // 4. Update TreatmentSession
    TreatmentSession session = treatmentSessionRepository.findById(sessionId).orElseThrow();
    session.setPatientPackageId(pkg.getId());
    session.setBillingType(BillingType.PACKAGE_DEDUCTION);
    session.setPaymentStatus(PaymentStatus.PACKAGE_COVERED);
    treatmentSessionRepository.save(session);
    
    return SessionBillingResult.builder()
        .billingType(BillingType.PACKAGE_DEDUCTION)
        .patientPackage(pkg)
        .invoiceGenerated(false)
        .build();
}
```

### 4.7 Package Exhaustion → Fallback to Per-Session
When `used_sessions >= total_sessions`:
1. Package status → `EXHAUSTED`
2. Next session for this patient: **auto-default to `PER_SESSION`** billing
3. Therapist can override if new package purchased

### 4.8 Package Expiry Handling
- Daily batch job (or `@Scheduled`): Scan `patient_packages` where `expiry_date < CURRENT_DATE` and `status = ACTIVE`
- Update status → `EXPIRED`
- Unused sessions **forfeited** (configurable via `billing.package_expiry_forfeit_sessions`)
- Notification to patient (future: email/SMS)

### 4.9 Credit Note Scenarios
| Scenario | Action | Package Effect |
| :--- | :--- | :--- |
| Session cancelled before completion | Void per-session invoice | N/A |
| Package purchased in error | Credit note full amount | PatientPackage cancelled, sessions restored if any used |
| Partial refund (discount dispute) | Credit note partial | N/A |
| Package session deducted in error | Credit note + session restored | `used_sessions--`, status `ACTIVE` |

### 4.10 Refund Processing
```java
@Transactional
public RefundResult processRefund(RefundRequest req) {
    Payment original = paymentRepository.findById(req.getPaymentId()).orElseThrow();
    
    // Validate: can only refund if payment is recent (configurable window) or admin override
    // Validate: amount <= original.amount - already_refunded
    
    // 1. Create refund payment (negative amount or separate refund table)
    Payment refund = Payment.builder()
        .paymentNo(paymentNumberGenerator.generateNext(LocalDate.now()) + "-RF")
        .invoiceId(original.getInvoiceId())
        .patientId(original.getPatientId())
        .amount(req.getAmount().negate()) // Negative
        .paymentMethod(original.getPaymentMethod())
        .transactionReference(req.getRefundReference())
        .paymentDate(LocalDateTime.now())
        .receivedBy(currentUserId())
        .notes("Refund: " + req.getReason())
        .isRefund(true)
        .originalPaymentId(original.getId())
        .build();
    
    // 2. Update invoice paid/balance
    Invoice invoice = invoiceRepository.findByIdWithLock(original.getInvoiceId()).orElseThrow();
    invoice.setPaidAmount(invoice.getPaidAmount().subtract(req.getAmount()));
    invoice.setBalanceAmount(invoice.getTotalAmount().subtract(invoice.getPaidAmount()));
    invoice.setPaymentStatus(
        invoice.getBalanceAmount().compareTo(BigDecimal.ZERO) <= 0 ? PaymentStatus.PAID : 
        invoice.getPaidAmount().compareTo(BigDecimal.ZERO) > 0 ? PaymentStatus.PARTIAL : PaymentStatus.UNPAID
    );
    invoiceRepository.save(invoice);
    
    return RefundResult.builder().refund(refund).updatedInvoice(invoice).build();
}
```

---

## 5. Per-Session Billing Flow (State Machine)

```
Appointment SCHEDULED
       │
       ▼
Therapist starts Treatment Session (DRAFT)
       │
       ▼
Session COMPLETED with billing_type = PER_SESSION
       │
       ├── Auto-generate Invoice (INV-YYYYMMDD-NNN)
       │   ├── service_amount = Service.base_rate (or therapist override)
       │   ├── travel_charge = Appointment.travel_charge (0 for clinic)
       │   ├── consumables = 0 (or manual entry)
       │   ├── tax = (subtotal) × tax%
       │   └── payment_status = UNPAID (or PAID if collect_now)
       │
       ▼
Invoice in UNPAID/PARTIAL
       │
       ├── Receptionist collects payment → PAY-YYYYMMDD-NNN
       │   ├── Updates invoice.paid_amount, balance_amount
       │   └── Updates invoice.payment_status
       │
       ▼
Invoice PAID (balance = 0)
```

---

## 6. Package Billing Flow (State Machine)

```
Patient purchases Package (PACKAGE_UPFRONT invoice PAID)
       │
       ▼
PatientPackage created: ACTIVE, used=0, remaining=total
       │
       ▼
Treatment Session → billing_type = PACKAGE_DEDUCTION
       │
       ├── Atomic: PatientPackage.used_sessions++ (PESSIMISTIC_WRITE)
       │   ├── If used >= total → status = EXHAUSTED
       │   └── No invoice generated
       │
       ├── Session.payment_status = PACKAGE_COVERED
       │
       ▼
PatientPackage remaining = total - used
       │
       ├── If EXHAUSTED → Next session defaults to PER_SESSION
       │
       ▼
Package EXPIRED (expiry_date passed) → status = EXPIRED, remaining forfeited
```

---

## 7. Payment Collection Workflows

### 7.1 Single Payment Collection
```mermaid
sequenceDiagram
    Receptionist->>Frontend: Select Invoice + Enter Amount + Method
    Frontend->>API: POST /invoices/{id}/payments
    API->>DB: BEGIN TRANSACTION
    API->>DB: INSERT payment (PAY-YYYYMMDD-NNN)
    API->>DB: UPDATE invoice paid/balance/status (ROW LOCK)
    API->>DB: COMMIT
    API-->>Frontend: PaymentDTO + Updated Invoice
    Frontend-->>Receptionist: Show Receipt (Print/PDF)
```

### 7.2 Bulk End-of-Day Collection
```
POST /api/v1/payments/bulk
{
  "payments": [
    { "invoiceId": 123, "amount": "500.00", "method": "CASH", "ref": null },
    { "invoiceId": 124, "amount": "1062.00", "method": "UPI", "ref": "UPI123" }
  ],
  "collectionDate": "2026-12-10",
  "collectedBy": 3
}
```
- Validates each invoice exists, amount ≤ balance
- Single transaction: all succeed or all rollback
- Generates sequential PAY numbers for each

### 7.3 Payment Methods
| Method | Code | Required Fields | Notes |
| :--- | :--- | :--- | :--- |
| Cash | `CASH` | None | Default |
| UPI | `UPI` | `transactionReference` | UPI transaction ID |
| Card | `CARD` | `transactionReference` | Last 4 digits / auth code |
| Bank Transfer | `BANK_TRANSFER` | `transactionReference` | NEFT/IMPS/RTGS UTR |

---

## 8. Frontend Components (React)

### 8.1 Invoice Workspace (`/billing/invoices`)
- **Master-Detail:** Left panel = filterable table; Right panel = selected invoice detail
- **Filters:** Date range, Patient search, Billing Model, Payment Status, Amount range
- **Actions:** Record Payment, Void (Admin), Print, Export
- **Role-Based Columns:** Therapist sees only Patient, Date, Session, Status (no amounts)

### 8.2 Payment Collection Modal
```tsx
<PaymentCollectionModal
  invoice={selectedInvoice}
  onSubmit={handlePayment}
  defaultMethod={lastUsedMethod}
  showQuickAmounts={[25, 50, 75, 100]} // % of balance
/>
```
- Validates amount ≤ balance
- Auto-focus amount field
- Keyboard shortcuts: Enter = submit, Escape = close

### 8.3 Package Sales Wizard (`/billing/packages/sell`)
- **Step 1:** Patient search/select
- **Step 2:** Package selection (cards with price, sessions, validity)
- **Step 3:** Discount entry (optional, with reason)
- **Step 4:** Payment method + reference
- **Step 5:** Review & Confirm → generates invoice + package + receipt

### 8.4 Patient Package Card (`/patients/{id}/packages`)
- Visual progress ring: `used / total` sessions
- Status badge: ACTIVE (green), EXHAUSTED (orange), EXPIRED (red)
- Days remaining countdown
- Quick action: "Use Session" (links to session creation with package preselected)

### 8.5 Aging Report Dashboard (`/billing/aging`)
- Stacked bar chart by bucket
- Drill-down: click bucket → filtered invoice list
- Export to Excel with patient details
- Highlight: invoices > 90 days overdue

---

## 9. Search & Filtering

### 9.1 Invoices
```
GET /api/v1/invoices?
  page=0&size=20&
  sort=invoiceDate,desc&
  patientId=42&
  billingModel=BILL_PER_SESSION,PACKAGE_UPFRONT&
  paymentStatus=UNPAID,PARTIAL&
  dateFrom=2026-11-01&dateTo=2026-12-31&
  amountMin=500&amountMax=5000&
  therapistId=5
```

### 9.2 Payments
```
GET /api/v1/payments?
  page=0&size=50&
  sort=paymentDate,desc&
  paymentMethod=UPI,CARD&
  dateFrom=2026-12-01&dateTo=2026-12-31&
  receivedBy=3
```

### 9.3 Patient Packages
```
GET /api/v1/patients/{patientId}/packages?
  status=ACTIVE,EXHAUSTED&
  includeExpired=false
```

---

## 10. Integration Events (Domain Events)

| Event | Payload | Consumers |
| :--- | :--- | :--- |
| `InvoiceGeneratedEvent` | `invoiceId, invoiceNo, patientId, billingModel, totalAmount, invoiceDate` | NotificationService (WhatsApp/SMS), AccountingSync, Analytics |
| `PaymentReceivedEvent` | `paymentId, paymentNo, invoiceId, patientId, amount, method, paymentDate` | NotificationService, PatientPortal, AccountingSync, AgingReportRefresh |
| `PackagePurchasedEvent` | `patientPackageId, patientId, packageId, totalSessions, expiryDate, amountPaid` | NotificationService, TreatmentSessionService (pre-select package), Analytics |
| `PackageSessionDeductedEvent` | `patientPackageId, sessionId, remainingSessions, isExhausted` | TreatmentSessionService, NotificationService (low balance alert) |
| `PackageExhaustedEvent` | `patientPackageId, patientId, packageName` | NotificationService, TreatmentSessionService (fallback to per-session) |
| `PackageExpiredEvent` | `patientPackageId, patientId, unusedSessionsForfeited` | NotificationService, Analytics |
| `CreditNoteIssuedEvent` | `creditNoteId, originalInvoiceId, patientId, amount, reason` | AccountingSync, NotificationService |
| `RefundProcessedEvent` | `refundId, originalPaymentId, patientId, amount, method` | AccountingSync, NotificationService |

---

## 11. Data Migration Notes (Laravel → Spring Boot)

### 11.1 Entity Mapping
| Laravel Model | Spring Entity | Key Differences |
| :--- | :--- | :--- |
| `Invoice` | `Invoice` | `billing_model` → `BillingModel` enum; computed fields (`subtotal`, `tax_amount`, `balance_amount`) stored for audit |
| `Payment` | `Payment` | `payment_method` → `PaymentMethod` enum; add `isRefund`, `originalPaymentId` for refund tracking |
| `PatientPackage` | `PatientPackage` | `remaining_sessions` computed property → `@Transient` getter; add `version` for optimistic locking on deduction |
| `Package` | `Package` | `package_type` field not in Laravel model; add if needed for future |
| `Service` | `Service` | `service_type` → `ServiceType` enum; `tax_percentage` per service |

### 11.2 Sequence Tables (Replace Laravel COUNT(*) Pattern)
```sql
-- MySQL/PostgreSQL compatible
CREATE TABLE invoice_sequences (
    sequence_date DATE NOT NULL PRIMARY KEY,
    counter INT UNSIGNED NOT NULL DEFAULT 0,
    version INT NOT NULL DEFAULT 0
);

CREATE TABLE payment_sequences (
    sequence_date DATE NOT NULL PRIMARY KEY,
    counter INT UNSIGNED NOT NULL DEFAULT 0,
    version INT NOT NULL DEFAULT 0
);
```

### 11.3 JPA Repository Patterns
```java
// Database-agnostic pagination
Page<Invoice> findByPatientIdAndInvoiceDateBetween(
    Long patientId, LocalDate from, LocalDate to, Pageable pageable);

// JPQL for aging report (dialect-independent)
@Query("""
    SELECT NEW com.physiocare.dto.AgingBucketDTO(
        CASE 
            WHEN CURRENT_DATE - i.invoiceDate <= 30 THEN 'CURRENT'
            WHEN CURRENT_DATE - i.invoiceDate <= 60 THEN 'OVERDUE_30'
            WHEN CURRENT_DATE - i.invoiceDate <= 90 THEN 'OVERDUE_60'
            ELSE 'OVERDUE_90'
        END,
        COUNT(i),
        SUM(i.balanceAmount)
    )
    FROM Invoice i
    WHERE i.paymentStatus IN ('UNPAID', 'PARTIAL')
    GROUP BY 
        CASE 
            WHEN CURRENT_DATE - i.invoiceDate <= 30 THEN 'CURRENT'
            WHEN CURRENT_DATE - i.invoiceDate <= 60 THEN 'OVERDUE_30'
            WHEN CURRENT_DATE - i.invoiceDate <= 90 THEN 'OVERDUE_60'
            ELSE 'OVERDUE_90'
        END
""")
List<AgingBucketDTO> getAgingReport();
```

---

## 12. Audit & Compliance

### 12.1 Invoice Audit Trail
```sql
CREATE TABLE invoice_audit (
    id BIGSERIAL PRIMARY KEY,
    invoice_id BIGINT NOT NULL,
    event_type VARCHAR(30) NOT NULL, -- CREATED, PAYMENT_RECEIVED, VOIDED, REFUNDED
    old_values JSONB,
    new_values JSONB,
    changed_by BIGINT NOT NULL,
    changed_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);
```

### 12.2 Payment Receipt Requirements (GST Compliance)
Each receipt (PAY-YYYYMMDD-NNN) must include:
- Clinic GSTIN
- Patient name & phone
- Invoice reference
- Payment method & transaction reference
- Amount in words & figures
- Date/time of collection
- Collected by (receptionist name)

### 12.3 Invoice Immutability Enforcement
- **Application Layer:** No UPDATE on `invoices` except `paid_amount`, `balance_amount`, `payment_status`, `notes`
- **Database Layer:** Trigger or constraint to prevent modification of `service_amount`, `travel_charge`, `tax_amount`, `total_amount`
- **Admin Override:** Void + Reissue (creates new invoice, original marked VOIDED)

### 12.4 Financial Year Lock
- Setting: `billing.financial_year_end_month` (default 3 = March)
- After year-end: No modifications to prior year invoices without Admin unlock
- Reports: Year-to-date, Quarter-to-date, Month-to-date

---

## 13. Configuration Settings (From Global Settings)

| Key | Default | Description |
| :--- | :--- | :--- |
| `billing.default_tax_percentage` | `18.00` | Default GST % if service has none |
| `billing.invoice_due_days` | `14` | Default due date offset from invoice date |
| `billing.package_expiry_forfeit_sessions` | `true` | Whether unused sessions forfeited on expiry |
| `billing.low_package_threshold` | `2` | Alert when remaining sessions ≤ this |
| `billing.payment_collection_window_days` | `30` | Days within which refund allowed without special approval |
| `billing.auto_allocate_payments_fifo` | `false` | Auto-apply unallocated payments to oldest invoices |
| `billing.financial_year_end_month` | `3` | Month (1-12) for financial year end |
| `billing.enable_consumables_tracking` | `false` | Track consumables per session (future) |
