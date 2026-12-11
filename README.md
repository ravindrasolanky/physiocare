# PhysioCare - Physiotherapy & Rehabilitation Center Management Platform

A decoupled Spring Boot 4.x (Java 21+) REST API with React 18 + TypeScript frontend, replacing the existing Laravel 13.x implementation.

## 🏗️ Architecture

```
┌─────────────────────────────────────────────────────────────┐
│                    PhysioCare Platform                       │
├─────────────────────────────┬────────────────────────────────┤
│        Backend (API)         │      Frontend (SPA)           │
│  Spring Boot 4.x + Java 21   │   React 18 + TypeScript + Vite│
│  Spring Security 7 + JWT     │   Tailwind CSS v3 + TanStack  │
│  Spring Data JPA + Flyway    │   Query + Zustand + React     │
│  PostgreSQL/MySQL + Testcont │   Router v6 + React Hook Form │
└─────────────────────────────┴────────────────────────────────┘
```

## 📁 Project Structure

```
physiocare/
├── app/
│   ├── backend/          # Spring Boot 4.x REST API
│   │   ├── src/main/java/com/physiocare/
│   │   │   ├── auth/           # Authentication (JWT, tokens)
│   │   │   ├── config/         # Config classes (Jackson, JPA, Cache)
│   │   │   ├── exception/      # Global exception handling (RFC 9457)
│   │   │   ├── security/       # Spring Security 7 config
│   │   │   └── user/           # User, Role, Permission entities
│   │   ├── src/test/           # Unit & integration tests
│   │   └── pom.xml
│   │
│   └── frontend/         # React 18 + TypeScript + Vite
│       ├── src/
│       │   ├── api/            # API layer (authApi)
│       │   ├── components/     # Reusable UI components
│       │   │   ├── auth/       # ProtectedRoute
│       │   │   └── layout/     # Layout, Sidebar, Header
│       │   ├── pages/          # Page components
│       │   │   ├── auth/       # LoginPage
│       │   │   ├── dashboard/  # DashboardPage
│       │   │   ├── patients/   # Patient CRUD pages
│       │   │   ├── appointments/
│       │   │   ├── billing/
│       │   │   └── settings/
│       │   ├── stores/         # Zustand stores (authStore)
│       │   ├── App.tsx         # Routes + RBAC
│       │   └── main.tsx        # Entry point
│       ├── package.json
│       ├── vite.config.ts
│       ├── tailwind.config.js
│       └── tsconfig.json
│
├── CLAUDE.md             # Implementation guide & progress tracking
├── spec/                 # Specification documents (source of truth)
└── docs/                 # Legacy UI references
```

## 🚀 Quick Start

### Prerequisites

- **Java 21+** (Temurin/Eclipse Adoptium recommended)
- **Node.js 20+** (LTS)
- **PostgreSQL 16** or **MySQL 8.0**
- **Docker** (for Testcontainers integration tests)

### Backend Setup

```bash
cd app/backend

# Configure database in src/main/resources/application.yml
# Default: PostgreSQL on localhost:5432/physiocare

# Run application
./mvnw spring-boot:run

# Run tests
./mvnw test

# Build JAR
./mvnw clean package

# Run with specific profile
./mvnw spring-boot:run -Dspring.profiles.active=dev
```

**Backend runs on**: `http://localhost:8080`

**API Base Path**: `/api/v1`

### Frontend Setup

```bash
cd app/frontend

# Install dependencies
npm install

# Development server (with hot reload)
npm run dev

# Production build
npm run build

# Preview production build
npm run preview

# Run tests
npm run test

# Type check
npm run typecheck
```

**Frontend runs on**: `http://localhost:5173` (proxies API to `http://localhost:8080`)

### Database Setup

The application uses **Flyway** for migrations. On first startup, it will:

1. Create the database schema (tables, indexes, constraints)
2. Insert default roles, permissions, and a default admin user

**Default Admin Credentials**:
- Username: `admin`
- Password: `admin123`

**Demo Users** (created by Flyway migration):
| Role | Username | Password |
|------|----------|----------|
| Admin | `admin` | `admin123` |
| Therapist | `therapist` | `therapist123` |
| Receptionist | `receptionist` | `receptionist123` |

## 🔐 Authentication API

| Method | Endpoint | Description |
|--------|----------|-------------|
| POST | `/api/v1/auth/login` | Login with username/password → returns access + refresh tokens |
| POST | `/api/v1/auth/refresh` | Refresh access token using refresh token |
| POST | `/api/v1/auth/logout` | Revoke refresh token (logout) |
| GET | `/api/v1/auth/me` | Get current user info with role & permissions |

### Login Request
```json
POST /api/v1/auth/login
Content-Type: application/json

{
  "username": "admin",
  "password": "admin123"
}
```

### Login Response
```json
{
  "accessToken": "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...",
  "refreshToken": "dGhpcyBpcyBhIHJlZnJlc2ggdG9rZW4...",
  "expiresIn": 900,
  "tokenType": "Bearer",
  "user": {
    "id": 1,
    "username": "admin",
    "clinicId": 1,
    "authorities": ["PATIENT_READ", "PATIENT_CREATE", "..."]
  }
}
```

### Using Tokens
Include the access token in subsequent requests:
```
Authorization: Bearer eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...
```

## 🧪 Testing

### Backend Tests
```bash
cd app/backend

# Run all tests
./mvnw test

# Run specific test class
./mvnw test -Dtest=AuthControllerTest

# Run with coverage
./mvnw test jacoco:report

# Integration tests (requires Docker)
./mvnw test -Dtest=*IntegrationTest
```

### Frontend Tests
```bash
cd app/frontend

# Run tests (watch mode)
npm run test

# Run tests once (CI mode)
npm run test -- --run

# Type check
npm run typecheck

# Lint
npm run lint
```

## 📋 API Documentation

**OpenAPI/Swagger UI**: `http://localhost:8080/swagger-ui.html`

**OpenAPI JSON**: `http://localhost:8080/v3/api-docs`

## 🎯 Current Implementation Status

### ✅ Phase 1: Foundation & Authentication (COMPLETE)

**Backend**:
- [x] Spring Boot 4.x project with Java 21
- [x] PostgreSQL/MySQL datasource configuration
- [x] Spring Security 7 with stateless JWT
- [x] Jackson 3 for JSON serialization
- [x] Flyway migration (V1__init.sql) with users, roles, permissions, refresh_tokens
- [x] JWT token generation/validation (access: 15min, refresh: 7 days)
- [x] Auth endpoints: login, refresh, logout, me
- [x] Global exception handler with RFC 9457 Problem Details
- [x] Role-based method security with `@PreAuthorize`
- [x] Unit tests: 6/6 AuthControllerTest passing

**Frontend**:
- [x] React 18 + TypeScript + Vite (SWC)
- [x] Tailwind CSS v3 with custom design tokens
- [x] TanStack Query for server state
- [x] Zustand for client state (auth persistence)
- [x] Axios interceptor with auto token refresh
- [x] React Router v6 with ProtectedRoute (RBAC)
- [x] Login page with React Hook Form + Zod validation
- [x] Dashboard with role-filtered quick actions
- [x] Layout with Sidebar + Header (permission-filtered nav)
- [x] Placeholder pages: Patients, Appointments, Billing, Settings
- [x] Production build successful

### 🔄 Phase 2: Patient EMR (NEXT)

- [ ] Patient JPA entity with all fields from spec
- [ ] Patient UID generation (PHY-YYYY-NNNN)
- [ ] PatientRepository with custom queries
- [ ] PatientService with business logic
- [ ] PatientController REST endpoints
- [ ] Frontend: Patient directory with search/filter
- [ ] Frontend: Patient create/edit/detail pages

## 🛠️ Development Commands

### Backend
```bash
# Format code
./mvnw spotless:apply

# Check formatting
./mvnw spotless:check

# Run with debug
./mvnw spring-boot:run -Dspring-boot.run.jvmArguments="-Xdebug -Xrunjdwp:transport=dt_socket,server=y,suspend=n,address=*:5005"
```

### Frontend
```bash
# Format code
npm run format

# Lint
npm run lint

# Build for production
npm run build
```

## 🔧 Configuration

### Backend (application.yml)
```yaml
spring:
  datasource:
    url: jdbc:postgresql://localhost:5432/physiocare
    username: physiocare
    password: password
  jpa:
    hibernate:
      ddl-auto: validate
    show-sql: false
  flyway:
    enabled: true

app:
  jwt:
    secret: ${JWT_SECRET:change-me-in-production-min-32-characters}
    access-token-expiry-ms: 900000      # 15 minutes
    refresh-token-expiry-ms: 604800000  # 7 days
```

### Frontend (vite.config.ts)
- API proxy: `/api` → `http://localhost:8080`
- Port: 5173

## 🐳 Docker (Optional)

```bash
# Build backend image
cd app/backend
./mvnw spring-boot:build-image

# Run with docker-compose (includes PostgreSQL)
docker-compose up -d
```

## 📚 Key Specifications

| Feature | Spec Document |
|---------|---------------|
| Architecture | `spec/00_overview_and_architecture.md` |
| RBAC & Permissions | `spec/01_user_roles_and_permissions.md` |
| Database Schema | `spec/02_database_schema.md` |
| Global Settings | `spec/03_global_settings.md` |
| Authentication | `spec/04_authentication.md` |
| Patient EMR | `spec/05_patient_emr.md` |
| Appointments | `spec/06_appointments_scheduling.md` |
| Treatment Sessions | `spec/07_treatment_sessions.md` |
| Billing & Invoicing | `spec/08_billing_invoicing.md` |
| Exercise Library | `spec/09_exercise_library.md` |
| Dashboards | `spec/10_dashboard_analytics.md` |
| Equipment | `spec/11_equipment_tracking.md` |

## 🔑 Identifier Formats

| Entity | Format | Example |
|--------|--------|---------|
| Patient UID | `PHY-{YYYY}-{0000}` | `PHY-2026-0001` |
| Appointment Code | `APT-{YYYYMMDD}-{000d}` | `APT-20261210-003` |
| Invoice Number | `INV-{YYYYMMDD}-{000d}` | `INV-20261210-014` |
| Payment Receipt | `PAY-{YYYYMMDD}-{000d}` | `PAY-20261210-009` |

## 🎨 Design System

- **Primary Color**: `#62845E` (Sage Green)
- **Background**: `#FAF7F2` (Ivory)
- **Font**: Plus Jakarta Sans
- **Spacing**: 4px base unit
- **Border Radius**: 8px (cards), 4px (inputs), 9999px (badges)

## 📦 Tech Stack Summary

### Backend
- Spring Boot 4.0.0-SNAPSHOT
- Java 21
- Spring Security 7
- Spring Data JPA / Hibernate
- Flyway
- Testcontainers (integration tests)
- JUnit 5 + Mockito + MockMvc
- Jackson 3
- Maven

### Frontend
- React 18.3
- TypeScript 5.5 (strict)
- Vite 5 (SWC)
- Tailwind CSS 3.4
- TanStack Query 5
- Zustand 4
- React Router 6
- React Hook Form 7 + Zod
- Axios
- Lucide React (icons)
- Vitest + React Testing Library

## 📄 License

Proprietary - PhysioCare Platform