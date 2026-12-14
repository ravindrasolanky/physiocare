# Environment Notes - PhysioCare

## Working Commands (Windows PowerShell)

### Backend (Spring Boot 4.x, Java 21, Maven)

```powershell
# Navigate to backend
cd d:\claude-projects\ph-app\code\physiocare\app\backend

# Run backend (starts on port 8089)
./mvnw spring-boot:run

# Run tests
./mvnw test

# Build (runs tests + packages)
./mvnw verify

# Clean build
./mvnw clean verify

# Run specific test class
./mvnw test -Dtest=AuthControllerTest

# Run with specific profile
./mvnw spring-boot:run -Dspring.profiles.active=dev
```

### Frontend (React 19 + TypeScript + Vite)

```powershell
# Navigate to frontend
cd d:\claude-projects\ph-app\code\physiocare\app\frontend

# Install dependencies
npm install

# Development server (port 5173, proxies to backend 8089)
npm run dev

# Production build
npm run build

# Run tests (Vitest)
npm run test

# Lint
npm run lint

# Type check
npm run typecheck
```

### Database

- **Backend port**: 8089 (configured in `application.yml`)
- **Frontend dev server**: 5173 (proxies `/api` to `http://localhost:8089`)
- **Testcontainers**: Uses MySQL 8.0 for integration tests (ephemeral)
- **Flyway migrations**: Run automatically on startup (`V1__init.sql`)

### Working Credentials

| Username | Password | Role |
|----------|----------|------|
| admin | admin123 | ADMIN |

### API Endpoints (Base: http://localhost:8089/api/v1)

| Method | Endpoint | Description | Auth Required |
|--------|----------|-------------|---------------|
| POST | `/auth/login` | Login - returns access + refresh tokens | No |
| POST | `/auth/refresh` | Refresh access token | Refresh token |
| POST | `/auth/logout` | Logout (blacklists refresh token) | Access token |
| GET | `/auth/me` | Current user profile | Access token |
| GET | `/patients` | List patients (paginated, searchable) | PATIENT_READ |
| POST | `/patients` | Create patient (auto-generates UID) | PATIENT_CREATE |
| GET | `/patients/{id}` | Get patient by ID (full EMR) | PATIENT_READ |
| GET | `/patients/uid/{patientUid}` | Get patient by UID | PATIENT_READ |
| PUT | `/patients/{id}` | Update patient | PATIENT_UPDATE |
| DELETE | `/patients/{id}` | Soft delete patient | PATIENT_DELETE |
| GET | `/patients/count` | Patient count for clinic | PATIENT_READ |
| GET | `/patients/count/status/{status}` | Patient count by status | PATIENT_READ |

### JWT Token Details

- **Access token**: 15 minutes expiry
- **Refresh token**: 7 days expiry
- **Algorithm**: HS256
- **Header**: `Authorization: Bearer <access_token>`

### Test Login (get tokens)

```powershell
# Login to get tokens
$body = @{ username = "admin"; password = "admin123" } | ConvertTo-Json
$response = Invoke-RestMethod -Uri "http://localhost:8089/api/v1/auth/login" -Method Post -Body $body -ContentType "application/json"
$accessToken = $response.accessToken
$refreshToken = $response.refreshToken

# Use access token
$headers = @{ Authorization = "Bearer $accessToken" }
Invoke-RestMethod -Uri "http://localhost:8089/api/v1/auth/me" -Method Get -Headers $headers
```

### Create Patient (correct payload - matches PatientCreateDTO)

```powershell
$patient = @{
    firstName = "John"
    lastName = "Doe"
    gender = "MALE"
    dateOfBirth = "1990-01-15"
    bloodGroup = "O+"
    phone = "9876543210"
    email = "john.doe@example.com"
    address = "123 Main Street, Springfield, IL 62701, USA"
    latitude = 39.7817
    longitude = -89.6501
    emergencyContactName = "Jane Doe"
    emergencyContactPhone = "9876543211"
    emergencyContactRelation = "Spouse"
    medicalHistory = "None"
    surgicalHistory = "Appendectomy 2010"
    allergies = "Penicillin"
    clinicId = 1
} | ConvertTo-Json -Depth 5

Invoke-RestMethod -Uri "http://localhost:8089/api/v1/patients" -Method Post -Body $patient -ContentType "application/json" -Headers $headers
```

### Notes

- **Patient UID format**: `PHY-YYYY-NNNN` (e.g., `PHY-2026-0001`)
- **Address field**: Single string (not split into city/state/postalCode/country)
- **Phone validation**: Must be exactly 10 digits
- **Gender enum**: `MALE`, `FEMALE`, `OTHER`
- **PatientStatus enum**: `ACTIVE`, `INACTIVE`, `DISCHARGED`
- **Swagger UI**: http://localhost:8089/swagger-ui.html
- **OpenAPI JSON**: http://localhost:8089/v3/api-docs