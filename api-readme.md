# PhysioCare API - Swagger Documentation & Usage Guide

## Accessing Swagger UI

| Interface | URL |
|-----------|-----|
| **Swagger UI** | http://localhost:8089/swagger-ui.html |
| **OpenAPI JSON** | http://localhost:8089/v3/api-docs |
| **OpenAPI YAML** | http://localhost:8089/v3/api-docs.yaml |

## Authentication Flow

All endpoints (except `/api/v1/auth/**`) require a valid JWT Bearer token.

### 1. Login to Get Tokens
```bash
curl -X POST http://localhost:8089/api/v1/auth/login \
  -H "Content-Type: application/json" \
  -d '{
    "username": "admin",
    "password": "admin123"
  }'
```

**Response:**
```json
{
  "accessToken": "eyJhbGciOiJIUzI1NiJ9...",
  "refreshToken": "eyJhbGciOiJIUzI1NiJ9...",
  "tokenType": "Bearer",
  "expiresIn": 900,
  "user": {
    "id": 1,
    "username": "admin",
    "role": "ADMIN",
    "permissions": ["PATIENT_READ", "PATIENT_CREATE", "PATIENT_UPDATE", "PATIENT_DELETE", ...]
  }
}
```

### 2. Use Access Token in Requests
```bash
export ACCESS_TOKEN="eyJhbGciOiJIUzI1NiJ9..."

curl -X GET http://localhost:8089/api/v1/patients \
  -H "Authorization: Bearer $ACCESS_TOKEN"
```

### 3. Refresh Access Token (when expired)
```bash
curl -X POST http://localhost:8089/api/v1/auth/refresh \
  -H "Content-Type: application/json" \
  -d '{"refreshToken": "<your-refresh-token>"}'
```

### 4. Logout
```bash
curl -X POST http://localhost:8089/api/v1/auth/logout \
  -H "Authorization: Bearer $ACCESS_TOKEN" \
  -H "Content-Type: application/json" \
  -d '{"refreshToken": "<your-refresh-token>"}'
```

### 5. Get Current User Profile
```bash
curl -X GET http://localhost:8089/api/v1/auth/me \
  -H "Authorization: Bearer $ACCESS_TOKEN"
```

---

## Patient API Endpoints

### List Patients (Paginated, Searchable, Filterable)
```bash
# Basic list
curl -X GET "http://localhost:8089/api/v1/patients" \
  -H "Authorization: Bearer $ACCESS_TOKEN"

# With pagination and sorting
curl -X GET "http://localhost:8089/api/v1/patients?page=0&size=20&sort=createdAt,desc" \
  -H "Authorization: Bearer $ACCESS_TOKEN"

# With search and filters
curl -X GET "http://localhost:8089/api/v1/patients?search=john&status=ACTIVE&gender=MALE&page=0&size=10" \
  -H "Authorization: Bearer $ACCESS_TOKEN"
```

**Query Parameters:**
| Parameter | Type | Description |
|-----------|------|-------------|
| `search` | string | Search by name, UID, phone |
| `status` | string | Filter by status: ACTIVE, DISCHARGED, INACTIVE |
| `gender` | string | Filter by gender: MALE, FEMALE, OTHER |
| `page` | integer | Page number (0-based) |
| `size` | integer | Page size (default 20) |
| `sort` | string | Sort format: `field,direction` (e.g., `createdAt,desc`) |

**Response:**
```json
{
  "content": [
    {
      "id": 1,
      "patientUid": "PHY-2026-0001",
      "fullName": "John Doe",
      "gender": "MALE",
      "age": 35,
      "phone": "+1234567890",
      "status": "ACTIVE",
      "createdAt": "2026-12-13T10:30:00"
    }
  ],
  "page": {
    "size": 20,
    "number": 0,
    "totalElements": 1,
    "totalPages": 1
  }
}
```

---

### Get Patient by ID (Full EMR View)
```bash
curl -X GET "http://localhost:8089/api/v1/patients/1" \
  -H "Authorization: Bearer $ACCESS_TOKEN"
```

**Response:**
```json
{
  "id": 1,
  "patientUid": "PHY-2026-0001",
  "firstName": "John",
  "lastName": "Doe",
  "fullName": "John Doe",
  "gender": "MALE",
  "dateOfBirth": "1989-05-15",
  "age": 35,
  "bloodGroup": "O+",
  "phone": "+1234567890",
  "email": "john.doe@example.com",
  "address": "123 Main St, City, State 12345",
  "latitude": 40.7128,
  "longitude": -74.0060,
  "emergencyContactName": "Jane Doe",
  "emergencyContactPhone": "+1987654321",
  "emergencyContactRelation": "Spouse",
  "medicalHistory": "Hypertension, Diabetes",
  "surgicalHistory": "Appendectomy 2010",
  "allergies": "Penicillin",
  "status": "ACTIVE",
  "clinicId": 1,
  "createdAt": "2026-12-13T10:30:00",
  "updatedAt": "2026-12-13T10:30:00"
}
```

---

### Get Patient by UID
```bash
curl -X GET "http://localhost:8089/api/v1/patients/uid/PHY-2026-0001" \
  -H "Authorization: Bearer $ACCESS_TOKEN"
```

---

### Create New Patient (Auto-generates UID: PHY-YYYY-NNNN)
```bash
curl -X POST "http://localhost:8089/api/v1/patients" \
  -H "Authorization: Bearer $ACCESS_TOKEN" \
  -H "Content-Type: application/json" \
  -d '{
    "firstName": "Jane",
    "lastName": "Smith",
    "gender": "FEMALE",
    "dateOfBirth": "1995-08-22",
    "bloodGroup": "A+",
    "phone": "+15551234567",
    "email": "jane.smith@example.com",
    "address": "456 Oak Ave, Town, State 67890",
    "latitude": 34.0522,
    "longitude": -118.2437,
    "emergencyContactName": "Bob Smith",
    "emergencyContactPhone": "+15559876543",
    "emergencyContactRelation": "Brother",
    "medicalHistory": "Asthma",
    "surgicalHistory": "",
    "allergies": "Latex",
    "clinicId": 1
  }'
```

**Response:** `201 Created` with Location header pointing to new resource

```json
{
  "id": 2,
  "patientUid": "PHY-2026-0002",
  "firstName": "Jane",
  "lastName": "Smith",
  "fullName": "Jane Smith",
  "gender": "FEMALE",
  "dateOfBirth": "1995-08-22",
  "age": 31,
  "bloodGroup": "A+",
  "phone": "+15551234567",
  "email": "jane.smith@example.com",
  "address": "456 Oak Ave, Town, State 67890",
  "latitude": 34.0522,
  "longitude": -118.2437,
  "emergencyContactName": "Bob Smith",
  "emergencyContactPhone": "+15559876543",
  "emergencyContactRelation": "Brother",
  "medicalHistory": "Asthma",
  "surgicalHistory": "",
  "allergies": "Latex",
  "status": "ACTIVE",
  "clinicId": 1,
  "createdAt": "2026-12-13T11:00:00",
  "updatedAt": "2026-12-13T11:00:00"
}
```

---

### Update Patient
```bash
curl -X PUT "http://localhost:8089/api/v1/patients/2" \
  -H "Authorization: Bearer $ACCESS_TOKEN" \
  -H "Content-Type: application/json" \
  -d '{
    "firstName": "Jane",
    "lastName": "Smith-Williams",
    "phone": "+15551112222",
    "address": "789 Pine Rd, Village, State 54321"
  }'
```

**Note:** All fields are optional in update - only send fields you want to change.

---

### Delete Patient (Soft Delete - Sets Status to INACTIVE)
```bash
curl -X DELETE "http://localhost:8089/api/v1/patients/2" \
  -H "Authorization: Bearer $ACCESS_TOKEN"
```

**Response:** `204 No Content`

---

### Get Patient Count for Clinic
```bash
curl -X GET "http://localhost:8089/api/v1/patients/count?clinicId=1" \
  -H "Authorization: Bearer $ACCESS_TOKEN"
```

**Response:** `{"total": 42}` (returns Long)

---

### Get Patient Count by Status for Clinic
```bash
curl -X GET "http://localhost:8089/api/v1/patients/count/status/ACTIVE?clinicId=1" \
  -H "Authorization: Bearer $ACCESS_TOKEN"
```

---

## Swagger UI Usage Instructions

### 1. Open Swagger UI
Navigate to: **http://localhost:8089/swagger-ui.html**

### 2. Authenticate
1. Click the **"Authorize"** button (🔒 icon, top-right)
2. In the dialog, enter: `Bearer <your-access-token>`
   - Get token from POST `/api/v1/auth/login`
   - Example: `Bearer eyJhbGciOiJIUzI1NiJ9...`
3. Click **Authorize**
4. Click **Close**

### 3. Test Endpoints
- Expand any endpoint (click on it)
- Click **"Try it out"**
- Fill in parameters/request body
- Click **"Execute"**
- View response (status code, headers, body)

### 4. Export/OpenAPI Spec
- JSON: http://localhost:8089/v3/api-docs
- YAML: http://localhost:8089/v3/api-docs.yaml

---

## Error Responses (RFC 9457 Problem Details)

All errors follow RFC 9457 format:

### 400 Bad Request (Validation Error)
```json
{
  "type": "about:blank",
  "title": "Constraint Violation",
  "status": 400,
  "detail": "Validation failed",
  "instance": "/api/v1/patients",
  "errors": [
    { "field": "phone", "message": "must be unique" },
    { "field": "email", "message": "must be a valid email" }
  ]
}
```

### 401 Unauthorized
```json
{
  "type": "about:blank",
  "title": "Unauthorized",
  "status": 401,
  "detail": "Invalid or expired token",
  "instance": "/api/v1/patients"
}
```

### 403 Forbidden
```json
{
  "type": "about:blank",
  "title": "Forbidden",
  "status": 403,
  "detail": "Insufficient permissions",
  "instance": "/api/v1/patients"
}
```

### 404 Not Found
```json
{
  "type": "about:blank",
  "title": "Not Found",
  "status": 404,
  "detail": "Patient not found with id: 999",
  "instance": "/api/v1/patients/999"
}
```

### 409 Conflict
```json
{
  "type": "about:blank",
  "title": "Conflict",
  "status": 409,
  "detail": "Phone number already exists",
  "instance": "/api/v1/patients"
}
```

---

## Test Credentials

| Username | Password | Role | Permissions |
|----------|----------|------|-------------|
| `admin` | `admin123` | ADMIN | All permissions |
| `therapist` | `therapist123` | THERAPIST | Clinical permissions |
| `receptionist` | `receptionist123` | RECEPTIONIST | Desk, queue, billing, patient permissions |

---

## Quick Test Script

```bash
#!/bin/bash
# Save as test-api.sh and run: bash test-api.sh

BASE_URL="http://localhost:8089"

# 1. Login
echo "=== LOGIN ==="
LOGIN_RESPONSE=$(curl -s -X POST "$BASE_URL/api/v1/auth/login" \
  -H "Content-Type: application/json" \
  -d '{"username": "admin", "password": "admin123"}')

ACCESS_TOKEN=$(echo $LOGIN_RESPONSE | jq -r '.accessToken')
REFRESH_TOKEN=$(echo $LOGIN_RESPONSE | jq -r '.refreshToken')

echo "Access Token: ${ACCESS_TOKEN:0:50}..."
echo "Refresh Token: ${REFRESH_TOKEN:0:50}..."

# 2. Get current user
echo -e "\n=== GET ME ==="
curl -s -X GET "$BASE_URL/api/v1/auth/me" \
  -H "Authorization: Bearer $ACCESS_TOKEN" | jq .

# 3. List patients (empty initially)
echo -e "\n=== LIST PATIENTS (before create) ==="
curl -s -X GET "$BASE_URL/api/v1/patients" \
  -H "Authorization: Bearer $ACCESS_TOKEN" | jq .

# 4. Create patient
echo -e "\n=== CREATE PATIENT ==="
CREATE_RESPONSE=$(curl -s -X POST "$BASE_URL/api/v1/patients" \
  -H "Authorization: Bearer $ACCESS_TOKEN" \
  -H "Content-Type: application/json" \
  -d '{
    "firstName": "Test",
    "lastName": "Patient",
    "gender": "MALE",
    "dateOfBirth": "1990-01-01",
    "phone": "+15550001111",
    "clinicId": 1
  }')

echo $CREATE_RESPONSE | jq .
PATIENT_ID=$(echo $CREATE_RESPONSE | jq -r '.id')
PATIENT_UID=$(echo $CREATE_RESPONSE | jq -r '.patientUid')

# 5. List patients (should have 1 now)
echo -e "\n=== LIST PATIENTS (after create) ==="
curl -s -X GET "$BASE_URL/api/v1/patients" \
  -H "Authorization: Bearer $ACCESS_TOKEN" | jq .

# 6. Get patient by ID
echo -e "\n=== GET PATIENT BY ID ($PATIENT_ID) ==="
curl -s -X GET "$BASE_URL/api/v1/patients/$PATIENT_ID" \
  -H "Authorization: Bearer $ACCESS_TOKEN" | jq .

# 7. Get patient by UID
echo -e "\n=== GET PATIENT BY UID ($PATIENT_UID) ==="
curl -s -X GET "$BASE_URL/api/v1/patients/uid/$PATIENT_UID" \
  -H "Authorization: Bearer $ACCESS_TOKEN" | jq .

# 8. Update patient
echo -e "\n=== UPDATE PATIENT ==="
curl -s -X PUT "$BASE_URL/api/v1/patients/$PATIENT_ID" \
  -H "Authorization: Bearer $ACCESS_TOKEN" \
  -H "Content-Type: application/json" \
  -d '{"phone": "+15559998888"}' | jq .

# 9. Get count
echo -e "\n=== PATIENT COUNT ==="
curl -s -X GET "$BASE_URL/api/v1/patients/count?clinicId=1" \
  -H "Authorization: Bearer $ACCESS_TOKEN" | jq .

# 10. Delete patient
echo -e "\n=== DELETE PATIENT ==="
curl -s -X DELETE "$BASE_URL/api/v1/patients/$PATIENT_ID" \
  -H "Authorization: Bearer $ACCESS_TOKEN" -w "\nStatus: %{http_code}\n"

# 11. Verify deleted
echo -e "\n=== LIST PATIENTS (after delete) ==="
curl -s -X GET "$BASE_URL/api/v1/patients" \
  -H "Authorization: Bearer $ACCESS_TOKEN" | jq .

echo -e "\n=== ALL TESTS COMPLETED ==="
```

---

## Development Notes

### Adding New Endpoints
1. Add `@Tag` on controller class
2. Add `@Operation`, `@ApiResponses`, `@Parameter` on each method
3. Add `@Schema(description = "...")` on DTO record fields
4. Rebuild: `mvn clean compile`
5. Swagger UI auto-updates on restart

### Running Tests
```bash
# Backend
cd app/backend && mvn test

# Frontend
cd app/frontend && npm test
```

### Building
```bash
# Backend
cd app/backend && mvn clean package

# Frontend
cd app/frontend && npm run build
```