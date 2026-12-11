# Screen Inventory - Laravel Physio App

Generated: 2026-12-10T07:22:25.572Z
Base URL: http://127.0.0.1:8000

## Pages by Role

### Guest Role

#### login (http://127.0.0.1:8000/login)

- **Title**: Login - PhysioCare Clinic Management
- **URL**: http://127.0.0.1:8000/login
- **Role**: guest

**Forms**:
- Action: http://127.0.0.1:8000/login (POST)
  Fields:
  - _token (hidden) - 
  - email (email) * - doctor@physiocare.com
  - password (password) * - ••••••••
  - remember (checkbox) - Remember this device

**Actions/Buttons**:
- Secure Sign In (button)
- 👑 Admin (button)
- 🩺 Doctor (button)
- 📋 Front Desk (button)

---

### Admin Role

#### patients.index (http://127.0.0.1:8000/patients)

- **Title**: Patients EMR - Physiotherapy & Rehab Center
- **URL**: http://127.0.0.1:8000/patients
- **Role**: admin

**Forms**:
- Action: http://127.0.0.1:8000/logout (POST)
  Fields:
  - _token (hidden) - 
- Action: http://127.0.0.1:8000/logout (POST)
  Fields:
  - _token (hidden) - 
- Action: http://127.0.0.1:8000/patients (GET)
  Fields:
  - search (text) - e.g. Amit Verma, 98450..., PHY-2026...
  - status (select) - undefined

**Navigation Links**:
- [PhysioCare
                    
                    Rehab & Home EMR](http://127.0.0.1:8000/)
- [Clinic Dashboard](http://127.0.0.1:8000/)
- [Patients Directory](http://127.0.0.1:8000/patients)
- [Appointments & Home Visits](http://127.0.0.1:8000/appointments)
- [Treatment Sessions](http://127.0.0.1:8000/sessions)
- [Billing & Invoices](http://127.0.0.1:8000/billing)
- [Exercise Library](http://127.0.0.1:8000/exercises)
- [Register Patient](http://127.0.0.1:8000/patients/create)
- [Schedule Visit](http://127.0.0.1:8000/appointments/create)

**Actions/Buttons**:
- Log Out (button)
- Filter Directory (button)

**Tables**:
- Headers: Patient Details, Contact & Location, Active Package / Sessions, Condition / Diagnosis, Status, Actions (3 rows)

---

#### patients.create (http://127.0.0.1:8000/patients/create)

- **Title**: Register Patient - Physiotherapy & Rehab Center
- **URL**: http://127.0.0.1:8000/patients/create
- **Role**: admin

**Forms**:
- Action: http://127.0.0.1:8000/logout (POST)
  Fields:
  - _token (hidden) - 
- Action: http://127.0.0.1:8000/logout (POST)
  Fields:
  - _token (hidden) - 
- Action: http://127.0.0.1:8000/patients (POST)
  Fields:
  - _token (hidden) - 
  - first_name (text) * - e.g. Ramesh
  - last_name (text) - e.g. Sharma
  - gender (select) * - undefined
  - age (number) - e.g. 45
  - dob (date) - 
  - blood_group (text) - e.g. O+
  - phone (text) * - +91 98765 43210
  - alternate_phone (text) - Relation / Phone
  - email (email) - patient@example.com
  - occupation (text) - e.g. Desk Job, Athlete, Retired
  - address (textarea) - Flat No, Building Name, Street / Sector...
  - landmark (text) - e.g. Opp. City Metro / Behind Apollo Clinic
  - city (text) - 
  - medical_history (textarea) - e.g. Lumbar disc herniation, post-stroke hemiplegia, frozen shoulder...
  - surgical_history (textarea) - e.g. Left Knee Replacement 3 weeks ago, metal plates in ankle...
  - allergies (text) - e.g. Tape adhesives, pain relief gels
  - referral_source (text) - e.g. Dr. K. Mehta (Ortho), Walk-in, Google

**Navigation Links**:
- [PhysioCare
                    
                    Rehab & Home EMR](http://127.0.0.1:8000/)
- [Clinic Dashboard](http://127.0.0.1:8000/)
- [Patients Directory](http://127.0.0.1:8000/patients)
- [Appointments & Home Visits](http://127.0.0.1:8000/appointments)
- [Treatment Sessions](http://127.0.0.1:8000/sessions)
- [Billing & Invoices](http://127.0.0.1:8000/billing)
- [Exercise Library](http://127.0.0.1:8000/exercises)
- [Register Patient](http://127.0.0.1:8000/patients/create)
- [Schedule Visit](http://127.0.0.1:8000/appointments/create)

**Actions/Buttons**:
- Log Out (button)
- Complete Registration & Create EMR (button)

---

#### patients.show (http://127.0.0.1:8000/patients/1)

- **Title**: Amit Verma - Patient EMR - Physiotherapy & Rehab Center
- **URL**: http://127.0.0.1:8000/patients/1
- **Role**: admin

**Forms**:
- Action: http://127.0.0.1:8000/logout (POST)
  Fields:
  - _token (hidden) - 
- Action: http://127.0.0.1:8000/logout (POST)
  Fields:
  - _token (hidden) - 

**Navigation Links**:
- [PhysioCare
                    
                    Rehab & Home EMR](http://127.0.0.1:8000/)
- [Clinic Dashboard](http://127.0.0.1:8000/)
- [Patients Directory](http://127.0.0.1:8000/patients)
- [Appointments & Home Visits](http://127.0.0.1:8000/appointments)
- [Treatment Sessions](http://127.0.0.1:8000/sessions)
- [Billing & Invoices](http://127.0.0.1:8000/billing)
- [Exercise Library](http://127.0.0.1:8000/exercises)
- [Register Patient](http://127.0.0.1:8000/patients/create)
- [Schedule Visit](http://127.0.0.1:8000/appointments/create)

**Actions/Buttons**:
- Log Out (button)

**Tables**:
- Headers: Invoice #, Date, Type, Total Amount, Status, View / Receipt (1 rows)

---

#### patients.edit (http://127.0.0.1:8000/patients/1/edit)

- **Title**: Edit Amit Verma - Physiotherapy & Rehab Center
- **URL**: http://127.0.0.1:8000/patients/1/edit
- **Role**: admin

**Forms**:
- Action: http://127.0.0.1:8000/logout (POST)
  Fields:
  - _token (hidden) - 
- Action: http://127.0.0.1:8000/logout (POST)
  Fields:
  - _token (hidden) - 
- Action: http://127.0.0.1:8000/patients/1 (POST)
  Fields:
  - _token (hidden) - 
  - _method (hidden) - 
  - first_name (text) * - 
  - last_name (text) - 
  - gender (select) * - undefined
  - age (number) - 
  - dob (date) - 
  - blood_group (text) - 
  - status (select) * - undefined
  - phone (text) * - 
  - emergency_contact_phone (text) - 
  - address (textarea) - 
  - landmark (text) - 
  - city (text) - 
  - medical_history (textarea) - 
  - surgical_history (textarea) - 

**Navigation Links**:
- [PhysioCare
                    
                    Rehab & Home EMR](http://127.0.0.1:8000/)
- [Clinic Dashboard](http://127.0.0.1:8000/)
- [Patients Directory](http://127.0.0.1:8000/patients)
- [Appointments & Home Visits](http://127.0.0.1:8000/appointments)
- [Treatment Sessions](http://127.0.0.1:8000/sessions)
- [Billing & Invoices](http://127.0.0.1:8000/billing)
- [Exercise Library](http://127.0.0.1:8000/exercises)
- [Register Patient](http://127.0.0.1:8000/patients/create)
- [Schedule Visit](http://127.0.0.1:8000/appointments/create)

**Actions/Buttons**:
- Log Out (button)
- Save Changes (button)

---

#### appointments.index (http://127.0.0.1:8000/appointments)

- **Title**: Appointments & Home Visits - Physiotherapy & Rehab Center
- **URL**: http://127.0.0.1:8000/appointments
- **Role**: admin

**Forms**:
- Action: http://127.0.0.1:8000/logout (POST)
  Fields:
  - _token (hidden) - 
- Action: http://127.0.0.1:8000/logout (POST)
  Fields:
  - _token (hidden) - 
- Action: http://127.0.0.1:8000/appointments (GET)
  Fields:
  - date (date) - 
  - location (select) - undefined
  - therapist_id (select) - undefined

**Navigation Links**:
- [PhysioCare
                    
                    Rehab & Home EMR](http://127.0.0.1:8000/)
- [Clinic Dashboard](http://127.0.0.1:8000/)
- [Patients Directory](http://127.0.0.1:8000/patients)
- [Appointments & Home Visits](http://127.0.0.1:8000/appointments)
- [Treatment Sessions](http://127.0.0.1:8000/sessions)
- [Billing & Invoices](http://127.0.0.1:8000/billing)
- [Exercise Library](http://127.0.0.1:8000/exercises)
- [Register Patient](http://127.0.0.1:8000/patients/create)
- [Schedule Visit](http://127.0.0.1:8000/appointments/create)

**Actions/Buttons**:
- Log Out (button)
- Filter Visits (button)

**Tables**:
- Headers: Apt # & Time, Patient Details, Location & Travel Fee, Assigned Therapist, Status, Actions (4 rows)

---

#### appointments.create (http://127.0.0.1:8000/appointments/create)

- **Title**: Schedule Appointment / Home Visit - Physiotherapy & Rehab Center
- **URL**: http://127.0.0.1:8000/appointments/create
- **Role**: admin

**Forms**:
- Action: http://127.0.0.1:8000/logout (POST)
  Fields:
  - _token (hidden) - 
- Action: http://127.0.0.1:8000/logout (POST)
  Fields:
  - _token (hidden) - 
- Action: http://127.0.0.1:8000/appointments (POST)
  Fields:
  - _token (hidden) - 
  - patient_id (select) * - undefined
  - service_location (radio) - 🏥 In-Clinic Appointment
                        
                        Patient visits center • Waiting token assigned
  - service_location (radio) - 🚗 Home Service Visit
                        
                        Therapist travels to patient • Travel fee added
  - home_address (textarea) - Full residential address for therapist navigation
  - home_landmark (text) - e.g. Near Metro / Opp. Park
  - travel_distance_km (number) - 
  - travel_charge (number) - 
  - travel_buffer_minutes (number) - 
  - therapist_id (select) * - undefined
  - service_id (select) - undefined
  - appointment_date (date) * - 
  - start_time (time) * - 
  - end_time (time) * - 
  - notes (textarea) - e.g. Bring portable IFT unit, post-op dressing check, wheelchair access required...

**Navigation Links**:
- [PhysioCare
                    
                    Rehab & Home EMR](http://127.0.0.1:8000/)
- [Clinic Dashboard](http://127.0.0.1:8000/)
- [Patients Directory](http://127.0.0.1:8000/patients)
- [Appointments & Home Visits](http://127.0.0.1:8000/appointments)
- [Treatment Sessions](http://127.0.0.1:8000/sessions)
- [Billing & Invoices](http://127.0.0.1:8000/billing)
- [Exercise Library](http://127.0.0.1:8000/exercises)
- [Register Patient](http://127.0.0.1:8000/patients/create)
- [Schedule Visit](http://127.0.0.1:8000/appointments/create)

**Actions/Buttons**:
- Log Out (button)
- Confirm & Book Appointment (button)

---

#### sessions.index (http://127.0.0.1:8000/sessions)

- **Title**: Treatment Sessions - Physiotherapy & Rehab Center
- **URL**: http://127.0.0.1:8000/sessions
- **Role**: admin

**Forms**:
- Action: http://127.0.0.1:8000/logout (POST)
  Fields:
  - _token (hidden) - 
- Action: http://127.0.0.1:8000/logout (POST)
  Fields:
  - _token (hidden) - 

**Navigation Links**:
- [PhysioCare
                    
                    Rehab & Home EMR](http://127.0.0.1:8000/)
- [Clinic Dashboard](http://127.0.0.1:8000/)
- [Patients Directory](http://127.0.0.1:8000/patients)
- [Appointments & Home Visits](http://127.0.0.1:8000/appointments)
- [Treatment Sessions](http://127.0.0.1:8000/sessions)
- [Billing & Invoices](http://127.0.0.1:8000/billing)
- [Exercise Library](http://127.0.0.1:8000/exercises)
- [Register Patient](http://127.0.0.1:8000/patients/create)
- [Schedule Visit](http://127.0.0.1:8000/appointments/create)

**Actions/Buttons**:
- Log Out (button)

**Tables**:
- Headers: Session # & Date, Patient Details, Therapist, Location, Pain (VAS), Billing & Payment, Details (2 rows)

---

#### sessions.create (http://127.0.0.1:8000/sessions/create)

- **Title**: Record Treatment Session & Attendance - Physiotherapy & Rehab Center
- **URL**: http://127.0.0.1:8000/sessions/create
- **Role**: admin

**Forms**:
- Action: http://127.0.0.1:8000/logout (POST)
  Fields:
  - _token (hidden) - 
- Action: http://127.0.0.1:8000/logout (POST)
  Fields:
  - _token (hidden) - 
- Action: http://127.0.0.1:8000/sessions (POST)
  Fields:
  - _token (hidden) - 
  - patient_id (select) * - undefined
  - therapist_id (select) * - undefined
  - session_date (date) * - 
  - service_location (select) * - undefined
  - current_pain_vas (range) - 
  - modalities_used[] (checkbox) - IFT (Interferential Therapy)
  - modalities_used[] (checkbox) - Ultrasound Therapy
  - modalities_used[] (checkbox) - TENS Therapy
  - modalities_used[] (checkbox) - Dry Needling
  - modalities_used[] (checkbox) - Manual Therapy / Mobilization
  - modalities_used[] (checkbox) - Cervical / Lumbar Traction
  - modalities_used[] (checkbox) - Cryotherapy / Ice Pack
  - modalities_used[] (checkbox) - Thermotherapy (Hot Pack)
  - modalities_used[] (checkbox) - Kinesiology Taping
  - modalities_used[] (checkbox) - Cupping Therapy
  - modalities_used[] (checkbox) - Therapeutic Exercise
  - modalities_used[] (checkbox) - Gait Training
  - exercises_done (textarea) - e.g. Pelvic bridges (3x10), Quad sets, Wall slides...
  - therapist_notes (textarea) - e.g. Swelling reduced, ROM improved by 10 deg, patient tolerated needling well...
  - billing_type (radio) - Option 1: Deduct from Active Package
                                                    
                    
                    
                        Punches 1 session attendance from the patient's prepaid package (Zero extra fees billed).
  - billing_type (radio) - Option 2: Bill Per Session (Pay-As-You-Go)
                    
                    
                        Instantly generates a single session invoice (Session fee + Home travel + Consumables).
  - session_fee (number) - 
  - travel_charge (number) - 
  - consumables_amount (number) - 
  - collect_payment_now (checkbox) - Collect & Settle Payment Now (Issue Paid Receipt)
  - payment_method (select) - undefined

**Navigation Links**:
- [PhysioCare
                    
                    Rehab & Home EMR](http://127.0.0.1:8000/)
- [Clinic Dashboard](http://127.0.0.1:8000/)
- [Patients Directory](http://127.0.0.1:8000/patients)
- [Appointments & Home Visits](http://127.0.0.1:8000/appointments)
- [Treatment Sessions](http://127.0.0.1:8000/sessions)
- [Billing & Invoices](http://127.0.0.1:8000/billing)
- [Exercise Library](http://127.0.0.1:8000/exercises)
- [Register Patient](http://127.0.0.1:8000/patients/create)
- [Schedule Visit](http://127.0.0.1:8000/appointments/create)

**Actions/Buttons**:
- Log Out (button)
- Complete Session & Generate Invoice (button)

---

#### sessions.show (http://127.0.0.1:8000/sessions/1)

- **Title**: Session #3 - Amit Verma - Physiotherapy & Rehab Center
- **URL**: http://127.0.0.1:8000/sessions/1
- **Role**: admin

**Forms**:
- Action: http://127.0.0.1:8000/logout (POST)
  Fields:
  - _token (hidden) - 
- Action: http://127.0.0.1:8000/logout (POST)
  Fields:
  - _token (hidden) - 

**Navigation Links**:
- [PhysioCare
                    
                    Rehab & Home EMR](http://127.0.0.1:8000/)
- [Clinic Dashboard](http://127.0.0.1:8000/)
- [Patients Directory](http://127.0.0.1:8000/patients)
- [Appointments & Home Visits](http://127.0.0.1:8000/appointments)
- [Treatment Sessions](http://127.0.0.1:8000/sessions)
- [Billing & Invoices](http://127.0.0.1:8000/billing)
- [Exercise Library](http://127.0.0.1:8000/exercises)
- [Register Patient](http://127.0.0.1:8000/patients/create)
- [Schedule Visit](http://127.0.0.1:8000/appointments/create)

**Actions/Buttons**:
- Log Out (button)

---

#### billing.index (http://127.0.0.1:8000/billing)

- **Title**: Billing & Invoices - Physiotherapy & Rehab Center
- **URL**: http://127.0.0.1:8000/billing
- **Role**: admin

**Forms**:
- Action: http://127.0.0.1:8000/logout (POST)
  Fields:
  - _token (hidden) - 
- Action: http://127.0.0.1:8000/logout (POST)
  Fields:
  - _token (hidden) - 

**Navigation Links**:
- [PhysioCare
                    
                    Rehab & Home EMR](http://127.0.0.1:8000/)
- [Clinic Dashboard](http://127.0.0.1:8000/)
- [Patients Directory](http://127.0.0.1:8000/patients)
- [Appointments & Home Visits](http://127.0.0.1:8000/appointments)
- [Treatment Sessions](http://127.0.0.1:8000/sessions)
- [Billing & Invoices](http://127.0.0.1:8000/billing)
- [Exercise Library](http://127.0.0.1:8000/exercises)
- [Register Patient](http://127.0.0.1:8000/patients/create)
- [Schedule Visit](http://127.0.0.1:8000/appointments/create)

**Actions/Buttons**:
- Log Out (button)

**Tables**:
- Headers: Invoice #, Patient Details, Billing Type, Breakdown (Session + Travel), Total Amount, Status, View / Receipt (2 rows)

---

#### billing.create-package (http://127.0.0.1:8000/billing/packages/create)

- **Title**: Sell Treatment Package - Physiotherapy & Rehab Center
- **URL**: http://127.0.0.1:8000/billing/packages/create
- **Role**: admin

**Forms**:
- Action: http://127.0.0.1:8000/logout (POST)
  Fields:
  - _token (hidden) - 
- Action: http://127.0.0.1:8000/logout (POST)
  Fields:
  - _token (hidden) - 
- Action: http://127.0.0.1:8000/billing/packages (POST)
  Fields:
  - _token (hidden) - 
  - patient_id (select) * - undefined
  - package_id (select) * - undefined
  - displayPrice (text) - 
  - discount_amount (number) - 
  - payment_method (select) * - undefined
  - transaction_reference (text) - e.g. UPI Ref #839401

**Navigation Links**:
- [PhysioCare
                    
                    Rehab & Home EMR](http://127.0.0.1:8000/)
- [Clinic Dashboard](http://127.0.0.1:8000/)
- [Patients Directory](http://127.0.0.1:8000/patients)
- [Appointments & Home Visits](http://127.0.0.1:8000/appointments)
- [Treatment Sessions](http://127.0.0.1:8000/sessions)
- [Billing & Invoices](http://127.0.0.1:8000/billing)
- [Exercise Library](http://127.0.0.1:8000/exercises)
- [Register Patient](http://127.0.0.1:8000/patients/create)
- [Schedule Visit](http://127.0.0.1:8000/appointments/create)

**Actions/Buttons**:
- Log Out (button)
- Generate Invoice & Settle Package (button)

---

#### exercises.index (http://127.0.0.1:8000/exercises)

- **Title**: Exercise Library & Digital Home Care - Physiotherapy & Rehab Center
- **URL**: http://127.0.0.1:8000/exercises
- **Role**: admin

**Forms**:
- Action: http://127.0.0.1:8000/logout (POST)
  Fields:
  - _token (hidden) - 
- Action: http://127.0.0.1:8000/logout (POST)
  Fields:
  - _token (hidden) - 
- Action: http://127.0.0.1:8000/exercises (GET)
  Fields:
  - target (select) - undefined
  - category (select) - undefined
- Action: http://127.0.0.1:8000/exercises/prescribe (POST)
  Fields:
  - _token (hidden) - 
  - exercise_id (hidden) - 
  - patient_id (select) * - undefined
  - therapist_id (select) * - undefined
  - sets (number) - 
  - repetitions (number) - 
  - hold_seconds (number) - 
  - frequency_times_daily (number) - 
- Action: http://127.0.0.1:8000/exercises/prescribe (POST)
  Fields:
  - _token (hidden) - 
  - exercise_id (hidden) - 
  - patient_id (select) * - undefined
  - therapist_id (select) * - undefined
  - sets (number) - 
  - repetitions (number) - 
  - hold_seconds (number) - 
  - frequency_times_daily (number) - 
- Action: http://127.0.0.1:8000/exercises/prescribe (POST)
  Fields:
  - _token (hidden) - 
  - exercise_id (hidden) - 
  - patient_id (select) * - undefined
  - therapist_id (select) * - undefined
  - sets (number) - 
  - repetitions (number) - 
  - hold_seconds (number) - 
  - frequency_times_daily (number) - 
- Action: http://127.0.0.1:8000/exercises/prescribe (POST)
  Fields:
  - _token (hidden) - 
  - exercise_id (hidden) - 
  - patient_id (select) * - undefined
  - therapist_id (select) * - undefined
  - sets (number) - 
  - repetitions (number) - 
  - hold_seconds (number) - 
  - frequency_times_daily (number) - 

**Navigation Links**:
- [PhysioCare
                    
                    Rehab & Home EMR](http://127.0.0.1:8000/)
- [Clinic Dashboard](http://127.0.0.1:8000/)
- [Patients Directory](http://127.0.0.1:8000/patients)
- [Appointments & Home Visits](http://127.0.0.1:8000/appointments)
- [Treatment Sessions](http://127.0.0.1:8000/sessions)
- [Billing & Invoices](http://127.0.0.1:8000/billing)
- [Exercise Library](http://127.0.0.1:8000/exercises)
- [Register Patient](http://127.0.0.1:8000/patients/create)
- [Schedule Visit](http://127.0.0.1:8000/appointments/create)

**Actions/Buttons**:
- Log Out (button)
- Filter Library (button)
- Prescribe to Patient Home Program → (button)
- Prescribe to Patient Home Program → (button)
- Prescribe to Patient Home Program → (button)
- Prescribe to Patient Home Program → (button)

---

### Therapist Role

#### patients.index (http://127.0.0.1:8000/patients)

- **Title**: Patients EMR - Physiotherapy & Rehab Center
- **URL**: http://127.0.0.1:8000/patients
- **Role**: therapist

**Forms**:
- Action: http://127.0.0.1:8000/logout (POST)
  Fields:
  - _token (hidden) - 
- Action: http://127.0.0.1:8000/logout (POST)
  Fields:
  - _token (hidden) - 
- Action: http://127.0.0.1:8000/patients (GET)
  Fields:
  - search (text) - e.g. Amit Verma, 98450..., PHY-2026...
  - status (select) - undefined

**Navigation Links**:
- [PhysioCare
                    
                    Rehab & Home EMR](http://127.0.0.1:8000/)
- [Clinical Dashboard](http://127.0.0.1:8000/)
- [Patients Directory](http://127.0.0.1:8000/patients)
- [My Schedule & Visits](http://127.0.0.1:8000/appointments)
- [Treatment Sessions](http://127.0.0.1:8000/sessions)
- [Exercise Library](http://127.0.0.1:8000/exercises)
- [+ Log Treatment Session](http://127.0.0.1:8000/sessions/create)
- [Schedule Visit](http://127.0.0.1:8000/appointments/create)

**Actions/Buttons**:
- Log Out (button)
- Filter Directory (button)

**Tables**:
- Headers: Patient Details, Contact & Location, Active Package / Sessions, Condition / Diagnosis, Status, Actions (3 rows)

---

#### patients.show (http://127.0.0.1:8000/patients/1)

- **Title**: Amit Verma - Patient EMR - Physiotherapy & Rehab Center
- **URL**: http://127.0.0.1:8000/patients/1
- **Role**: therapist

**Forms**:
- Action: http://127.0.0.1:8000/logout (POST)
  Fields:
  - _token (hidden) - 
- Action: http://127.0.0.1:8000/logout (POST)
  Fields:
  - _token (hidden) - 

**Navigation Links**:
- [PhysioCare
                    
                    Rehab & Home EMR](http://127.0.0.1:8000/)
- [Clinical Dashboard](http://127.0.0.1:8000/)
- [Patients Directory](http://127.0.0.1:8000/patients)
- [My Schedule & Visits](http://127.0.0.1:8000/appointments)
- [Treatment Sessions](http://127.0.0.1:8000/sessions)
- [Exercise Library](http://127.0.0.1:8000/exercises)
- [+ Log Treatment Session](http://127.0.0.1:8000/sessions/create)
- [Schedule Visit](http://127.0.0.1:8000/appointments/create)

**Actions/Buttons**:
- Log Out (button)

**Tables**:
- Headers: Invoice #, Date, Type, Total Amount, Status, View / Receipt (1 rows)

---

#### appointments.index (http://127.0.0.1:8000/appointments)

- **Title**: Appointments & Home Visits - Physiotherapy & Rehab Center
- **URL**: http://127.0.0.1:8000/appointments
- **Role**: therapist

**Forms**:
- Action: http://127.0.0.1:8000/logout (POST)
  Fields:
  - _token (hidden) - 
- Action: http://127.0.0.1:8000/logout (POST)
  Fields:
  - _token (hidden) - 
- Action: http://127.0.0.1:8000/appointments (GET)
  Fields:
  - date (date) - 
  - location (select) - undefined
  - therapist_id (select) - undefined

**Navigation Links**:
- [PhysioCare
                    
                    Rehab & Home EMR](http://127.0.0.1:8000/)
- [Clinical Dashboard](http://127.0.0.1:8000/)
- [Patients Directory](http://127.0.0.1:8000/patients)
- [My Schedule & Visits](http://127.0.0.1:8000/appointments)
- [Treatment Sessions](http://127.0.0.1:8000/sessions)
- [Exercise Library](http://127.0.0.1:8000/exercises)
- [+ Log Treatment Session](http://127.0.0.1:8000/sessions/create)
- [Schedule Visit](http://127.0.0.1:8000/appointments/create)

**Actions/Buttons**:
- Log Out (button)
- Filter Visits (button)

**Tables**:
- Headers: Apt # & Time, Patient Details, Location & Travel Fee, Assigned Therapist, Status, Actions (4 rows)

---

#### sessions.index (http://127.0.0.1:8000/sessions)

- **Title**: Treatment Sessions - Physiotherapy & Rehab Center
- **URL**: http://127.0.0.1:8000/sessions
- **Role**: therapist

**Forms**:
- Action: http://127.0.0.1:8000/logout (POST)
  Fields:
  - _token (hidden) - 
- Action: http://127.0.0.1:8000/logout (POST)
  Fields:
  - _token (hidden) - 

**Navigation Links**:
- [PhysioCare
                    
                    Rehab & Home EMR](http://127.0.0.1:8000/)
- [Clinical Dashboard](http://127.0.0.1:8000/)
- [Patients Directory](http://127.0.0.1:8000/patients)
- [My Schedule & Visits](http://127.0.0.1:8000/appointments)
- [Treatment Sessions](http://127.0.0.1:8000/sessions)
- [Exercise Library](http://127.0.0.1:8000/exercises)
- [+ Log Treatment Session](http://127.0.0.1:8000/sessions/create)
- [Schedule Visit](http://127.0.0.1:8000/appointments/create)

**Actions/Buttons**:
- Log Out (button)

**Tables**:
- Headers: Session # & Date, Patient Details, Therapist, Location, Pain (VAS), Billing & Payment, Details (2 rows)

---

#### sessions.create (http://127.0.0.1:8000/sessions/create)

- **Title**: Record Treatment Session & Attendance - Physiotherapy & Rehab Center
- **URL**: http://127.0.0.1:8000/sessions/create
- **Role**: therapist

**Forms**:
- Action: http://127.0.0.1:8000/logout (POST)
  Fields:
  - _token (hidden) - 
- Action: http://127.0.0.1:8000/logout (POST)
  Fields:
  - _token (hidden) - 
- Action: http://127.0.0.1:8000/sessions (POST)
  Fields:
  - _token (hidden) - 
  - patient_id (select) * - undefined
  - therapist_id (select) * - undefined
  - session_date (date) * - 
  - service_location (select) * - undefined
  - current_pain_vas (range) - 
  - modalities_used[] (checkbox) - IFT (Interferential Therapy)
  - modalities_used[] (checkbox) - Ultrasound Therapy
  - modalities_used[] (checkbox) - TENS Therapy
  - modalities_used[] (checkbox) - Dry Needling
  - modalities_used[] (checkbox) - Manual Therapy / Mobilization
  - modalities_used[] (checkbox) - Cervical / Lumbar Traction
  - modalities_used[] (checkbox) - Cryotherapy / Ice Pack
  - modalities_used[] (checkbox) - Thermotherapy (Hot Pack)
  - modalities_used[] (checkbox) - Kinesiology Taping
  - modalities_used[] (checkbox) - Cupping Therapy
  - modalities_used[] (checkbox) - Therapeutic Exercise
  - modalities_used[] (checkbox) - Gait Training
  - exercises_done (textarea) - e.g. Pelvic bridges (3x10), Quad sets, Wall slides...
  - therapist_notes (textarea) - e.g. Swelling reduced, ROM improved by 10 deg, patient tolerated needling well...
  - billing_type (radio) - Option 1: Deduct from Active Package
                                                    
                    
                    
                        Punches 1 session attendance from the patient's prepaid package (Zero extra fees billed).
  - billing_type (radio) - Option 2: Bill Per Session (Pay-As-You-Go)
                    
                    
                        Instantly generates a single session invoice (Session fee + Home travel + Consumables).
  - session_fee (number) - 
  - travel_charge (number) - 
  - consumables_amount (number) - 
  - collect_payment_now (checkbox) - Collect & Settle Payment Now (Issue Paid Receipt)
  - payment_method (select) - undefined

**Navigation Links**:
- [PhysioCare
                    
                    Rehab & Home EMR](http://127.0.0.1:8000/)
- [Clinical Dashboard](http://127.0.0.1:8000/)
- [Patients Directory](http://127.0.0.1:8000/patients)
- [My Schedule & Visits](http://127.0.0.1:8000/appointments)
- [Treatment Sessions](http://127.0.0.1:8000/sessions)
- [Exercise Library](http://127.0.0.1:8000/exercises)
- [+ Log Treatment Session](http://127.0.0.1:8000/sessions/create)
- [Schedule Visit](http://127.0.0.1:8000/appointments/create)

**Actions/Buttons**:
- Log Out (button)
- Complete Session & Generate Invoice (button)

---

#### sessions.show (http://127.0.0.1:8000/sessions/1)

- **Title**: Session #3 - Amit Verma - Physiotherapy & Rehab Center
- **URL**: http://127.0.0.1:8000/sessions/1
- **Role**: therapist

**Forms**:
- Action: http://127.0.0.1:8000/logout (POST)
  Fields:
  - _token (hidden) - 
- Action: http://127.0.0.1:8000/logout (POST)
  Fields:
  - _token (hidden) - 

**Navigation Links**:
- [PhysioCare
                    
                    Rehab & Home EMR](http://127.0.0.1:8000/)
- [Clinical Dashboard](http://127.0.0.1:8000/)
- [Patients Directory](http://127.0.0.1:8000/patients)
- [My Schedule & Visits](http://127.0.0.1:8000/appointments)
- [Treatment Sessions](http://127.0.0.1:8000/sessions)
- [Exercise Library](http://127.0.0.1:8000/exercises)
- [+ Log Treatment Session](http://127.0.0.1:8000/sessions/create)
- [Schedule Visit](http://127.0.0.1:8000/appointments/create)

**Actions/Buttons**:
- Log Out (button)

---

#### exercises.index (http://127.0.0.1:8000/exercises)

- **Title**: Exercise Library & Digital Home Care - Physiotherapy & Rehab Center
- **URL**: http://127.0.0.1:8000/exercises
- **Role**: therapist

**Forms**:
- Action: http://127.0.0.1:8000/logout (POST)
  Fields:
  - _token (hidden) - 
- Action: http://127.0.0.1:8000/logout (POST)
  Fields:
  - _token (hidden) - 
- Action: http://127.0.0.1:8000/exercises (GET)
  Fields:
  - target (select) - undefined
  - category (select) - undefined
- Action: http://127.0.0.1:8000/exercises/prescribe (POST)
  Fields:
  - _token (hidden) - 
  - exercise_id (hidden) - 
  - patient_id (select) * - undefined
  - therapist_id (select) * - undefined
  - sets (number) - 
  - repetitions (number) - 
  - hold_seconds (number) - 
  - frequency_times_daily (number) - 
- Action: http://127.0.0.1:8000/exercises/prescribe (POST)
  Fields:
  - _token (hidden) - 
  - exercise_id (hidden) - 
  - patient_id (select) * - undefined
  - therapist_id (select) * - undefined
  - sets (number) - 
  - repetitions (number) - 
  - hold_seconds (number) - 
  - frequency_times_daily (number) - 
- Action: http://127.0.0.1:8000/exercises/prescribe (POST)
  Fields:
  - _token (hidden) - 
  - exercise_id (hidden) - 
  - patient_id (select) * - undefined
  - therapist_id (select) * - undefined
  - sets (number) - 
  - repetitions (number) - 
  - hold_seconds (number) - 
  - frequency_times_daily (number) - 
- Action: http://127.0.0.1:8000/exercises/prescribe (POST)
  Fields:
  - _token (hidden) - 
  - exercise_id (hidden) - 
  - patient_id (select) * - undefined
  - therapist_id (select) * - undefined
  - sets (number) - 
  - repetitions (number) - 
  - hold_seconds (number) - 
  - frequency_times_daily (number) - 

**Navigation Links**:
- [PhysioCare
                    
                    Rehab & Home EMR](http://127.0.0.1:8000/)
- [Clinical Dashboard](http://127.0.0.1:8000/)
- [Patients Directory](http://127.0.0.1:8000/patients)
- [My Schedule & Visits](http://127.0.0.1:8000/appointments)
- [Treatment Sessions](http://127.0.0.1:8000/sessions)
- [Exercise Library](http://127.0.0.1:8000/exercises)
- [+ Log Treatment Session](http://127.0.0.1:8000/sessions/create)
- [Schedule Visit](http://127.0.0.1:8000/appointments/create)

**Actions/Buttons**:
- Log Out (button)
- Filter Library (button)
- Prescribe to Patient Home Program → (button)
- Prescribe to Patient Home Program → (button)
- Prescribe to Patient Home Program → (button)
- Prescribe to Patient Home Program → (button)

---

#### patients.index (http://127.0.0.1:8000/patients)

- **Title**: Patients EMR - Physiotherapy & Rehab Center
- **URL**: http://127.0.0.1:8000/patients
- **Role**: therapist

**Forms**:
- Action: http://127.0.0.1:8000/logout (POST)
  Fields:
  - _token (hidden) - 
- Action: http://127.0.0.1:8000/logout (POST)
  Fields:
  - _token (hidden) - 
- Action: http://127.0.0.1:8000/patients (GET)
  Fields:
  - search (text) - e.g. Amit Verma, 98450..., PHY-2026...
  - status (select) - undefined

**Navigation Links**:
- [PhysioCare
                    
                    Rehab & Home EMR](http://127.0.0.1:8000/)
- [Clinical Dashboard](http://127.0.0.1:8000/)
- [Patients Directory](http://127.0.0.1:8000/patients)
- [My Schedule & Visits](http://127.0.0.1:8000/appointments)
- [Treatment Sessions](http://127.0.0.1:8000/sessions)
- [Exercise Library](http://127.0.0.1:8000/exercises)
- [+ Log Treatment Session](http://127.0.0.1:8000/sessions/create)
- [Schedule Visit](http://127.0.0.1:8000/appointments/create)

**Actions/Buttons**:
- Log Out (button)
- Filter Directory (button)

**Tables**:
- Headers: Patient Details, Contact & Location, Active Package / Sessions, Condition / Diagnosis, Status, Actions (3 rows)

---

#### patients.show (http://127.0.0.1:8000/patients/1)

- **Title**: Amit Verma - Patient EMR - Physiotherapy & Rehab Center
- **URL**: http://127.0.0.1:8000/patients/1
- **Role**: therapist

**Forms**:
- Action: http://127.0.0.1:8000/logout (POST)
  Fields:
  - _token (hidden) - 
- Action: http://127.0.0.1:8000/logout (POST)
  Fields:
  - _token (hidden) - 

**Navigation Links**:
- [PhysioCare
                    
                    Rehab & Home EMR](http://127.0.0.1:8000/)
- [Clinical Dashboard](http://127.0.0.1:8000/)
- [Patients Directory](http://127.0.0.1:8000/patients)
- [My Schedule & Visits](http://127.0.0.1:8000/appointments)
- [Treatment Sessions](http://127.0.0.1:8000/sessions)
- [Exercise Library](http://127.0.0.1:8000/exercises)
- [+ Log Treatment Session](http://127.0.0.1:8000/sessions/create)
- [Schedule Visit](http://127.0.0.1:8000/appointments/create)

**Actions/Buttons**:
- Log Out (button)

**Tables**:
- Headers: Invoice #, Date, Type, Total Amount, Status, View / Receipt (1 rows)

---

#### appointments.index (http://127.0.0.1:8000/appointments)

- **Title**: Appointments & Home Visits - Physiotherapy & Rehab Center
- **URL**: http://127.0.0.1:8000/appointments
- **Role**: therapist

**Forms**:
- Action: http://127.0.0.1:8000/logout (POST)
  Fields:
  - _token (hidden) - 
- Action: http://127.0.0.1:8000/logout (POST)
  Fields:
  - _token (hidden) - 
- Action: http://127.0.0.1:8000/appointments (GET)
  Fields:
  - date (date) - 
  - location (select) - undefined
  - therapist_id (select) - undefined

**Navigation Links**:
- [PhysioCare
                    
                    Rehab & Home EMR](http://127.0.0.1:8000/)
- [Clinical Dashboard](http://127.0.0.1:8000/)
- [Patients Directory](http://127.0.0.1:8000/patients)
- [My Schedule & Visits](http://127.0.0.1:8000/appointments)
- [Treatment Sessions](http://127.0.0.1:8000/sessions)
- [Exercise Library](http://127.0.0.1:8000/exercises)
- [+ Log Treatment Session](http://127.0.0.1:8000/sessions/create)
- [Schedule Visit](http://127.0.0.1:8000/appointments/create)

**Actions/Buttons**:
- Log Out (button)
- Filter Visits (button)

**Tables**:
- Headers: Apt # & Time, Patient Details, Location & Travel Fee, Assigned Therapist, Status, Actions (4 rows)

---

#### sessions.index (http://127.0.0.1:8000/sessions)

- **Title**: Treatment Sessions - Physiotherapy & Rehab Center
- **URL**: http://127.0.0.1:8000/sessions
- **Role**: therapist

**Forms**:
- Action: http://127.0.0.1:8000/logout (POST)
  Fields:
  - _token (hidden) - 
- Action: http://127.0.0.1:8000/logout (POST)
  Fields:
  - _token (hidden) - 

**Navigation Links**:
- [PhysioCare
                    
                    Rehab & Home EMR](http://127.0.0.1:8000/)
- [Clinical Dashboard](http://127.0.0.1:8000/)
- [Patients Directory](http://127.0.0.1:8000/patients)
- [My Schedule & Visits](http://127.0.0.1:8000/appointments)
- [Treatment Sessions](http://127.0.0.1:8000/sessions)
- [Exercise Library](http://127.0.0.1:8000/exercises)
- [+ Log Treatment Session](http://127.0.0.1:8000/sessions/create)
- [Schedule Visit](http://127.0.0.1:8000/appointments/create)

**Actions/Buttons**:
- Log Out (button)

**Tables**:
- Headers: Session # & Date, Patient Details, Therapist, Location, Pain (VAS), Billing & Payment, Details (2 rows)

---

#### sessions.create (http://127.0.0.1:8000/sessions/create)

- **Title**: Record Treatment Session & Attendance - Physiotherapy & Rehab Center
- **URL**: http://127.0.0.1:8000/sessions/create
- **Role**: therapist

**Forms**:
- Action: http://127.0.0.1:8000/logout (POST)
  Fields:
  - _token (hidden) - 
- Action: http://127.0.0.1:8000/logout (POST)
  Fields:
  - _token (hidden) - 
- Action: http://127.0.0.1:8000/sessions (POST)
  Fields:
  - _token (hidden) - 
  - patient_id (select) * - undefined
  - therapist_id (select) * - undefined
  - session_date (date) * - 
  - service_location (select) * - undefined
  - current_pain_vas (range) - 
  - modalities_used[] (checkbox) - IFT (Interferential Therapy)
  - modalities_used[] (checkbox) - Ultrasound Therapy
  - modalities_used[] (checkbox) - TENS Therapy
  - modalities_used[] (checkbox) - Dry Needling
  - modalities_used[] (checkbox) - Manual Therapy / Mobilization
  - modalities_used[] (checkbox) - Cervical / Lumbar Traction
  - modalities_used[] (checkbox) - Cryotherapy / Ice Pack
  - modalities_used[] (checkbox) - Thermotherapy (Hot Pack)
  - modalities_used[] (checkbox) - Kinesiology Taping
  - modalities_used[] (checkbox) - Cupping Therapy
  - modalities_used[] (checkbox) - Therapeutic Exercise
  - modalities_used[] (checkbox) - Gait Training
  - exercises_done (textarea) - e.g. Pelvic bridges (3x10), Quad sets, Wall slides...
  - therapist_notes (textarea) - e.g. Swelling reduced, ROM improved by 10 deg, patient tolerated needling well...
  - billing_type (radio) - Option 1: Deduct from Active Package
                                                    
                    
                    
                        Punches 1 session attendance from the patient's prepaid package (Zero extra fees billed).
  - billing_type (radio) - Option 2: Bill Per Session (Pay-As-You-Go)
                    
                    
                        Instantly generates a single session invoice (Session fee + Home travel + Consumables).
  - session_fee (number) - 
  - travel_charge (number) - 
  - consumables_amount (number) - 
  - collect_payment_now (checkbox) - Collect & Settle Payment Now (Issue Paid Receipt)
  - payment_method (select) - undefined

**Navigation Links**:
- [PhysioCare
                    
                    Rehab & Home EMR](http://127.0.0.1:8000/)
- [Clinical Dashboard](http://127.0.0.1:8000/)
- [Patients Directory](http://127.0.0.1:8000/patients)
- [My Schedule & Visits](http://127.0.0.1:8000/appointments)
- [Treatment Sessions](http://127.0.0.1:8000/sessions)
- [Exercise Library](http://127.0.0.1:8000/exercises)
- [+ Log Treatment Session](http://127.0.0.1:8000/sessions/create)
- [Schedule Visit](http://127.0.0.1:8000/appointments/create)

**Actions/Buttons**:
- Log Out (button)
- Complete Session & Generate Invoice (button)

---

#### sessions.show (http://127.0.0.1:8000/sessions/1)

- **Title**: Session #3 - Amit Verma - Physiotherapy & Rehab Center
- **URL**: http://127.0.0.1:8000/sessions/1
- **Role**: therapist

**Forms**:
- Action: http://127.0.0.1:8000/logout (POST)
  Fields:
  - _token (hidden) - 
- Action: http://127.0.0.1:8000/logout (POST)
  Fields:
  - _token (hidden) - 

**Navigation Links**:
- [PhysioCare
                    
                    Rehab & Home EMR](http://127.0.0.1:8000/)
- [Clinical Dashboard](http://127.0.0.1:8000/)
- [Patients Directory](http://127.0.0.1:8000/patients)
- [My Schedule & Visits](http://127.0.0.1:8000/appointments)
- [Treatment Sessions](http://127.0.0.1:8000/sessions)
- [Exercise Library](http://127.0.0.1:8000/exercises)
- [+ Log Treatment Session](http://127.0.0.1:8000/sessions/create)
- [Schedule Visit](http://127.0.0.1:8000/appointments/create)

**Actions/Buttons**:
- Log Out (button)

---

#### exercises.index (http://127.0.0.1:8000/exercises)

- **Title**: Exercise Library & Digital Home Care - Physiotherapy & Rehab Center
- **URL**: http://127.0.0.1:8000/exercises
- **Role**: therapist

**Forms**:
- Action: http://127.0.0.1:8000/logout (POST)
  Fields:
  - _token (hidden) - 
- Action: http://127.0.0.1:8000/logout (POST)
  Fields:
  - _token (hidden) - 
- Action: http://127.0.0.1:8000/exercises (GET)
  Fields:
  - target (select) - undefined
  - category (select) - undefined
- Action: http://127.0.0.1:8000/exercises/prescribe (POST)
  Fields:
  - _token (hidden) - 
  - exercise_id (hidden) - 
  - patient_id (select) * - undefined
  - therapist_id (select) * - undefined
  - sets (number) - 
  - repetitions (number) - 
  - hold_seconds (number) - 
  - frequency_times_daily (number) - 
- Action: http://127.0.0.1:8000/exercises/prescribe (POST)
  Fields:
  - _token (hidden) - 
  - exercise_id (hidden) - 
  - patient_id (select) * - undefined
  - therapist_id (select) * - undefined
  - sets (number) - 
  - repetitions (number) - 
  - hold_seconds (number) - 
  - frequency_times_daily (number) - 
- Action: http://127.0.0.1:8000/exercises/prescribe (POST)
  Fields:
  - _token (hidden) - 
  - exercise_id (hidden) - 
  - patient_id (select) * - undefined
  - therapist_id (select) * - undefined
  - sets (number) - 
  - repetitions (number) - 
  - hold_seconds (number) - 
  - frequency_times_daily (number) - 
- Action: http://127.0.0.1:8000/exercises/prescribe (POST)
  Fields:
  - _token (hidden) - 
  - exercise_id (hidden) - 
  - patient_id (select) * - undefined
  - therapist_id (select) * - undefined
  - sets (number) - 
  - repetitions (number) - 
  - hold_seconds (number) - 
  - frequency_times_daily (number) - 

**Navigation Links**:
- [PhysioCare
                    
                    Rehab & Home EMR](http://127.0.0.1:8000/)
- [Clinical Dashboard](http://127.0.0.1:8000/)
- [Patients Directory](http://127.0.0.1:8000/patients)
- [My Schedule & Visits](http://127.0.0.1:8000/appointments)
- [Treatment Sessions](http://127.0.0.1:8000/sessions)
- [Exercise Library](http://127.0.0.1:8000/exercises)
- [+ Log Treatment Session](http://127.0.0.1:8000/sessions/create)
- [Schedule Visit](http://127.0.0.1:8000/appointments/create)

**Actions/Buttons**:
- Log Out (button)
- Filter Library (button)
- Prescribe to Patient Home Program → (button)
- Prescribe to Patient Home Program → (button)
- Prescribe to Patient Home Program → (button)
- Prescribe to Patient Home Program → (button)

---

### Receptionist Role

#### patients.index (http://127.0.0.1:8000/patients)

- **Title**: Patients EMR - Physiotherapy & Rehab Center
- **URL**: http://127.0.0.1:8000/patients
- **Role**: receptionist

**Forms**:
- Action: http://127.0.0.1:8000/logout (POST)
  Fields:
  - _token (hidden) - 
- Action: http://127.0.0.1:8000/logout (POST)
  Fields:
  - _token (hidden) - 
- Action: http://127.0.0.1:8000/patients (GET)
  Fields:
  - search (text) - e.g. Amit Verma, 98450..., PHY-2026...
  - status (select) - undefined

**Navigation Links**:
- [PhysioCare
                    
                    Rehab & Home EMR](http://127.0.0.1:8000/)
- [Front Desk Dashboard](http://127.0.0.1:8000/)
- [Patients Directory](http://127.0.0.1:8000/patients)
- [Appointments & Home Visits](http://127.0.0.1:8000/appointments)
- [Billing & Invoices](http://127.0.0.1:8000/billing)
- [Register Patient](http://127.0.0.1:8000/patients/create)
- [Schedule Visit](http://127.0.0.1:8000/appointments/create)
- [Desk Collections](http://127.0.0.1:8000/billing)

**Actions/Buttons**:
- Log Out (button)
- Filter Directory (button)

**Tables**:
- Headers: Patient Details, Contact & Location, Active Package / Sessions, Condition / Diagnosis, Status, Actions (3 rows)

---

#### patients.create (http://127.0.0.1:8000/patients/create)

- **Title**: Register Patient - Physiotherapy & Rehab Center
- **URL**: http://127.0.0.1:8000/patients/create
- **Role**: receptionist

**Forms**:
- Action: http://127.0.0.1:8000/logout (POST)
  Fields:
  - _token (hidden) - 
- Action: http://127.0.0.1:8000/logout (POST)
  Fields:
  - _token (hidden) - 
- Action: http://127.0.0.1:8000/patients (POST)
  Fields:
  - _token (hidden) - 
  - first_name (text) * - e.g. Ramesh
  - last_name (text) - e.g. Sharma
  - gender (select) * - undefined
  - age (number) - e.g. 45
  - dob (date) - 
  - blood_group (text) - e.g. O+
  - phone (text) * - +91 98765 43210
  - alternate_phone (text) - Relation / Phone
  - email (email) - patient@example.com
  - occupation (text) - e.g. Desk Job, Athlete, Retired
  - address (textarea) - Flat No, Building Name, Street / Sector...
  - landmark (text) - e.g. Opp. City Metro / Behind Apollo Clinic
  - city (text) - 
  - medical_history (textarea) - e.g. Lumbar disc herniation, post-stroke hemiplegia, frozen shoulder...
  - surgical_history (textarea) - e.g. Left Knee Replacement 3 weeks ago, metal plates in ankle...
  - allergies (text) - e.g. Tape adhesives, pain relief gels
  - referral_source (text) - e.g. Dr. K. Mehta (Ortho), Walk-in, Google

**Navigation Links**:
- [PhysioCare
                    
                    Rehab & Home EMR](http://127.0.0.1:8000/)
- [Front Desk Dashboard](http://127.0.0.1:8000/)
- [Patients Directory](http://127.0.0.1:8000/patients)
- [Appointments & Home Visits](http://127.0.0.1:8000/appointments)
- [Billing & Invoices](http://127.0.0.1:8000/billing)
- [Register Patient](http://127.0.0.1:8000/patients/create)
- [Schedule Visit](http://127.0.0.1:8000/appointments/create)
- [Desk Collections](http://127.0.0.1:8000/billing)

**Actions/Buttons**:
- Log Out (button)
- Complete Registration & Create EMR (button)

---

#### patients.show (http://127.0.0.1:8000/patients/1)

- **Title**: Amit Verma - Patient EMR - Physiotherapy & Rehab Center
- **URL**: http://127.0.0.1:8000/patients/1
- **Role**: receptionist

**Forms**:
- Action: http://127.0.0.1:8000/logout (POST)
  Fields:
  - _token (hidden) - 
- Action: http://127.0.0.1:8000/logout (POST)
  Fields:
  - _token (hidden) - 

**Navigation Links**:
- [PhysioCare
                    
                    Rehab & Home EMR](http://127.0.0.1:8000/)
- [Front Desk Dashboard](http://127.0.0.1:8000/)
- [Patients Directory](http://127.0.0.1:8000/patients)
- [Appointments & Home Visits](http://127.0.0.1:8000/appointments)
- [Billing & Invoices](http://127.0.0.1:8000/billing)
- [Register Patient](http://127.0.0.1:8000/patients/create)
- [Schedule Visit](http://127.0.0.1:8000/appointments/create)
- [Desk Collections](http://127.0.0.1:8000/billing)

**Actions/Buttons**:
- Log Out (button)

**Tables**:
- Headers: Invoice #, Date, Type, Total Amount, Status, View / Receipt (1 rows)

---

#### patients.edit (http://127.0.0.1:8000/patients/1/edit)

- **Title**: Edit Amit Verma - Physiotherapy & Rehab Center
- **URL**: http://127.0.0.1:8000/patients/1/edit
- **Role**: receptionist

**Forms**:
- Action: http://127.0.0.1:8000/logout (POST)
  Fields:
  - _token (hidden) - 
- Action: http://127.0.0.1:8000/logout (POST)
  Fields:
  - _token (hidden) - 
- Action: http://127.0.0.1:8000/patients/1 (POST)
  Fields:
  - _token (hidden) - 
  - _method (hidden) - 
  - first_name (text) * - 
  - last_name (text) - 
  - gender (select) * - undefined
  - age (number) - 
  - dob (date) - 
  - blood_group (text) - 
  - status (select) * - undefined
  - phone (text) * - 
  - emergency_contact_phone (text) - 
  - address (textarea) - 
  - landmark (text) - 
  - city (text) - 
  - medical_history (textarea) - 
  - surgical_history (textarea) - 

**Navigation Links**:
- [PhysioCare
                    
                    Rehab & Home EMR](http://127.0.0.1:8000/)
- [Front Desk Dashboard](http://127.0.0.1:8000/)
- [Patients Directory](http://127.0.0.1:8000/patients)
- [Appointments & Home Visits](http://127.0.0.1:8000/appointments)
- [Billing & Invoices](http://127.0.0.1:8000/billing)
- [Register Patient](http://127.0.0.1:8000/patients/create)
- [Schedule Visit](http://127.0.0.1:8000/appointments/create)
- [Desk Collections](http://127.0.0.1:8000/billing)

**Actions/Buttons**:
- Log Out (button)
- Save Changes (button)

---

#### appointments.index (http://127.0.0.1:8000/appointments)

- **Title**: Appointments & Home Visits - Physiotherapy & Rehab Center
- **URL**: http://127.0.0.1:8000/appointments
- **Role**: receptionist

**Forms**:
- Action: http://127.0.0.1:8000/logout (POST)
  Fields:
  - _token (hidden) - 
- Action: http://127.0.0.1:8000/logout (POST)
  Fields:
  - _token (hidden) - 
- Action: http://127.0.0.1:8000/appointments (GET)
  Fields:
  - date (date) - 
  - location (select) - undefined
  - therapist_id (select) - undefined

**Navigation Links**:
- [PhysioCare
                    
                    Rehab & Home EMR](http://127.0.0.1:8000/)
- [Front Desk Dashboard](http://127.0.0.1:8000/)
- [Patients Directory](http://127.0.0.1:8000/patients)
- [Appointments & Home Visits](http://127.0.0.1:8000/appointments)
- [Billing & Invoices](http://127.0.0.1:8000/billing)
- [Register Patient](http://127.0.0.1:8000/patients/create)
- [Schedule Visit](http://127.0.0.1:8000/appointments/create)
- [Desk Collections](http://127.0.0.1:8000/billing)

**Actions/Buttons**:
- Log Out (button)
- Filter Visits (button)

**Tables**:
- Headers: Apt # & Time, Patient Details, Location & Travel Fee, Assigned Therapist, Status, Actions (4 rows)

---

#### appointments.create (http://127.0.0.1:8000/appointments/create)

- **Title**: Schedule Appointment / Home Visit - Physiotherapy & Rehab Center
- **URL**: http://127.0.0.1:8000/appointments/create
- **Role**: receptionist

**Forms**:
- Action: http://127.0.0.1:8000/logout (POST)
  Fields:
  - _token (hidden) - 
- Action: http://127.0.0.1:8000/logout (POST)
  Fields:
  - _token (hidden) - 
- Action: http://127.0.0.1:8000/appointments (POST)
  Fields:
  - _token (hidden) - 
  - patient_id (select) * - undefined
  - service_location (radio) - 🏥 In-Clinic Appointment
                        
                        Patient visits center • Waiting token assigned
  - service_location (radio) - 🚗 Home Service Visit
                        
                        Therapist travels to patient • Travel fee added
  - home_address (textarea) - Full residential address for therapist navigation
  - home_landmark (text) - e.g. Near Metro / Opp. Park
  - travel_distance_km (number) - 
  - travel_charge (number) - 
  - travel_buffer_minutes (number) - 
  - therapist_id (select) * - undefined
  - service_id (select) - undefined
  - appointment_date (date) * - 
  - start_time (time) * - 
  - end_time (time) * - 
  - notes (textarea) - e.g. Bring portable IFT unit, post-op dressing check, wheelchair access required...

**Navigation Links**:
- [PhysioCare
                    
                    Rehab & Home EMR](http://127.0.0.1:8000/)
- [Front Desk Dashboard](http://127.0.0.1:8000/)
- [Patients Directory](http://127.0.0.1:8000/patients)
- [Appointments & Home Visits](http://127.0.0.1:8000/appointments)
- [Billing & Invoices](http://127.0.0.1:8000/billing)
- [Register Patient](http://127.0.0.1:8000/patients/create)
- [Schedule Visit](http://127.0.0.1:8000/appointments/create)
- [Desk Collections](http://127.0.0.1:8000/billing)

**Actions/Buttons**:
- Log Out (button)
- Confirm & Book Appointment (button)

---

#### sessions.index (http://127.0.0.1:8000/sessions)

- **Title**: Treatment Sessions - Physiotherapy & Rehab Center
- **URL**: http://127.0.0.1:8000/sessions
- **Role**: receptionist

**Forms**:
- Action: http://127.0.0.1:8000/logout (POST)
  Fields:
  - _token (hidden) - 
- Action: http://127.0.0.1:8000/logout (POST)
  Fields:
  - _token (hidden) - 

**Navigation Links**:
- [PhysioCare
                    
                    Rehab & Home EMR](http://127.0.0.1:8000/)
- [Front Desk Dashboard](http://127.0.0.1:8000/)
- [Patients Directory](http://127.0.0.1:8000/patients)
- [Appointments & Home Visits](http://127.0.0.1:8000/appointments)
- [Billing & Invoices](http://127.0.0.1:8000/billing)
- [Register Patient](http://127.0.0.1:8000/patients/create)
- [Schedule Visit](http://127.0.0.1:8000/appointments/create)
- [Desk Collections](http://127.0.0.1:8000/billing)

**Actions/Buttons**:
- Log Out (button)

**Tables**:
- Headers: Session # & Date, Patient Details, Therapist, Location, Pain (VAS), Billing & Payment, Details (2 rows)

---

#### sessions.show (http://127.0.0.1:8000/sessions/1)

- **Title**: Session #3 - Amit Verma - Physiotherapy & Rehab Center
- **URL**: http://127.0.0.1:8000/sessions/1
- **Role**: receptionist

**Forms**:
- Action: http://127.0.0.1:8000/logout (POST)
  Fields:
  - _token (hidden) - 
- Action: http://127.0.0.1:8000/logout (POST)
  Fields:
  - _token (hidden) - 

**Navigation Links**:
- [PhysioCare
                    
                    Rehab & Home EMR](http://127.0.0.1:8000/)
- [Front Desk Dashboard](http://127.0.0.1:8000/)
- [Patients Directory](http://127.0.0.1:8000/patients)
- [Appointments & Home Visits](http://127.0.0.1:8000/appointments)
- [Billing & Invoices](http://127.0.0.1:8000/billing)
- [Register Patient](http://127.0.0.1:8000/patients/create)
- [Schedule Visit](http://127.0.0.1:8000/appointments/create)
- [Desk Collections](http://127.0.0.1:8000/billing)

**Actions/Buttons**:
- Log Out (button)

---

#### billing.index (http://127.0.0.1:8000/billing)

- **Title**: Billing & Invoices - Physiotherapy & Rehab Center
- **URL**: http://127.0.0.1:8000/billing
- **Role**: receptionist

**Forms**:
- Action: http://127.0.0.1:8000/logout (POST)
  Fields:
  - _token (hidden) - 
- Action: http://127.0.0.1:8000/logout (POST)
  Fields:
  - _token (hidden) - 

**Navigation Links**:
- [PhysioCare
                    
                    Rehab & Home EMR](http://127.0.0.1:8000/)
- [Front Desk Dashboard](http://127.0.0.1:8000/)
- [Patients Directory](http://127.0.0.1:8000/patients)
- [Appointments & Home Visits](http://127.0.0.1:8000/appointments)
- [Billing & Invoices](http://127.0.0.1:8000/billing)
- [Register Patient](http://127.0.0.1:8000/patients/create)
- [Schedule Visit](http://127.0.0.1:8000/appointments/create)
- [Desk Collections](http://127.0.0.1:8000/billing)

**Actions/Buttons**:
- Log Out (button)

**Tables**:
- Headers: Invoice #, Patient Details, Billing Type, Breakdown (Session + Travel), Total Amount, Status, View / Receipt (2 rows)

---

#### billing.create-package (http://127.0.0.1:8000/billing/packages/create)

- **Title**: Sell Treatment Package - Physiotherapy & Rehab Center
- **URL**: http://127.0.0.1:8000/billing/packages/create
- **Role**: receptionist

**Forms**:
- Action: http://127.0.0.1:8000/logout (POST)
  Fields:
  - _token (hidden) - 
- Action: http://127.0.0.1:8000/logout (POST)
  Fields:
  - _token (hidden) - 
- Action: http://127.0.0.1:8000/billing/packages (POST)
  Fields:
  - _token (hidden) - 
  - patient_id (select) * - undefined
  - package_id (select) * - undefined
  - displayPrice (text) - 
  - discount_amount (number) - 
  - payment_method (select) * - undefined
  - transaction_reference (text) - e.g. UPI Ref #839401

**Navigation Links**:
- [PhysioCare
                    
                    Rehab & Home EMR](http://127.0.0.1:8000/)
- [Front Desk Dashboard](http://127.0.0.1:8000/)
- [Patients Directory](http://127.0.0.1:8000/patients)
- [Appointments & Home Visits](http://127.0.0.1:8000/appointments)
- [Billing & Invoices](http://127.0.0.1:8000/billing)
- [Register Patient](http://127.0.0.1:8000/patients/create)
- [Schedule Visit](http://127.0.0.1:8000/appointments/create)
- [Desk Collections](http://127.0.0.1:8000/billing)

**Actions/Buttons**:
- Log Out (button)
- Generate Invoice & Settle Package (button)

---

## Access Errors / Unreachable Pages

- **dashboard** (/dashboard): Error page
- **billing.show** (/billing/1): Error page
- **exercises.prescribe** (/exercises/1/prescribe): Error page
- **dashboard** (/dashboard): Error page
- **exercises.prescribe** (/exercises/1/prescribe): Error page
- **dashboard** (/dashboard): Error page
- **exercises.prescribe** (/exercises/1/prescribe): Error page
- **dashboard** (/dashboard): Error page
- **billing.show** (/billing/1): Error page

