# PhysioCare - Authentication & Authorization Module Specification

> **Target Platform:** Spring Boot 4.x (Java 21+) + React 19 with TypeScript strict mode and Vite (Function components only)  
> **Source Platform:** Laravel 13.x (PHP 8.3)  
> **Security Stack:** Spring Security 7 + JWT (Stateless) + Jackson 3  
> **Source Reference:** Laravel Sanctum Session Auth + Middleware (`auth`, `guest`, `role:`)  
> **Protocol:** OAuth2 Resource Owner Password Credentials Grant (simplified) + Refresh Token Rotation

---

## 1. Authentication Flow Overview

```
┌─────────────┐     1. POST /auth/login      ┌──────────────────┐
│  React SPA  │ ───────────────────────────► │  Spring Boot API │
│  (Client)   │ ◄─────────────────────────── │  (Auth Server)   │
└─────────────┘     2. JWT Access + Refresh   └──────────────────┘
       │                                    │
       │ 3. Authorization: Bearer <access>  │
       ▼                                    ▼
┌─────────────┐                     ┌──────────────────┐
│  Protected  │ ◄─────────────────► │  Resource Server │
│  Resources  │     4. Validate     │  (Same Process)  │
└─────────────┘                     └──────────────────┘
```

---

## 2. API Endpoints

### 2.1 Public Endpoints (No Auth Required)

| Method | Endpoint | Description | Request Body | Response |
| :--- | :--- | :--- | :--- | :--- |
| `POST` | `/api/v1/auth/login` | Authenticate user, issue tokens | `LoginRequest` | `AuthResponse` |
| `POST` | `/api/v1/auth/refresh` | Rotate refresh token, issue new access | `RefreshRequest` | `AuthResponse` |
| `POST` | `/api/v1/auth/logout` | Invalidate refresh token (blacklist) | `RefreshRequest` | `204 No Content` |
| `GET` | `/api/v1/auth/me` | Get current user profile (requires valid access token) | - | `UserProfileDTO` |
| `POST` | `/api/v1/auth/forgot-password` | Initiate password reset email | `ForgotPasswordRequest` | `202 Accepted` |
| `POST` | `/api/v1/auth/reset-password` | Complete password reset with token | `ResetPasswordRequest` | `200 OK` |

### 2.2 Protected Endpoints (Require Valid JWT)

| Method | Endpoint | Description | Roles |
| :--- | :--- | :--- | :--- |
| `PUT` | `/api/v1/auth/me/password` | Change own password | All |
| `PUT` | `/api/v1/auth/me/profile` | Update own profile (name, phone) | All |
| `POST` | `/api/v1/auth/impersonate/{userId}` | Admin impersonation (audit logged) | ADMIN |

---

## 3. Request/Response DTOs

### 3.1 Login Request
```json
POST /api/v1/auth/login
Content-Type: application/json

{
  "email": "therapist@clinic.com",
  "password": "securePassword123",
  "rememberMe": false
}
```

| Field | Type | Required | Validation |
| :--- | :--- | :--- | :--- |
| `email` | string | Yes | Valid email, exists in `users` table |
| `password` | string | Yes | Min 8 chars (validated server-side) |
| `rememberMe` | boolean | No | Extends refresh token TTL to 30 days |

### 3.2 Auth Response (Success)
```json
{
  "accessToken": "eyJhbGciOiJIUzI1NiJ9...",
  "refreshToken": "dGhpcyBpcyBhIHJlZnJl...",
  "tokenType": "Bearer",
  "expiresIn": 900,
  "user": {
    "id": 12,
    "name": "Dr. Priya Sharma",
    "email": "therapist@clinic.com",
    "phone": "+91-9876543210",
    "role": "THERAPIST",
    "status": "ACTIVE",
    "therapistProfile": {
      "id": 5,
      "specialization": "Sports Physiotherapy",
      "licenseNumber": "PT-2020-00123",
      "consultationFee": 500.00,
      "homeVisitFee": 800.00,
      "isAvailableForHomeVisits": true
    }
  }
}
```

### 3.3 Refresh Request
```json
POST /api/v1/auth/refresh
Content-Type: application/json

{
  "refreshToken": "dGhpcyBpcyBhIHJlZnJl..."
}
```

### 3.4 Error Responses

| HTTP Status | Error Code | Message | Scenario |
| :--- | :--- | :--- | :--- |
| `401` | `INVALID_CREDENTIALS` | "Invalid email or password" | Wrong password / non-existent email |
| `401` | `ACCOUNT_INACTIVE` | "Account is deactivated. Contact administrator." | `users.status = 'inactive'` |
| `401` | `TOKEN_EXPIRED` | "Access token expired" | JWT `exp` claim passed |
| `401` | `TOKEN_INVALID` | "Invalid or malformed token" | Signature verification failed |
| `401` | `REFRESH_TOKEN_REVOKED` | "Refresh token revoked. Please login again." | Token blacklisted or rotated |
| `401` | `REFRESH_TOKEN_EXPIRED` | "Refresh token expired. Please login again." | Refresh TTL exceeded |
| `403` | `ACCESS_DENIED` | "Insufficient permissions for this resource" | Role mismatch on `@PreAuthorize` |
| `429` | `TOO_MANY_ATTEMPTS` | "Too many login attempts. Try again in 15 minutes." | Rate limit exceeded |

---

## 4. JWT Token Specification

### 4.1 Access Token Claims (JWS - HS256)
```json
{
  "iss": "physiocare",
  "sub": "12",
  "aud": "physiocare-client",
  "iat": 1702200000,
  "exp": 1702200900,
  "jti": "a1b2c3d4-uuid",
  "email": "therapist@clinic.com",
  "roles": ["THERAPIST"],
  "permissions": [
    "patient:read:clinical",
    "session:create",
    "session:complete",
    "exercise:prescribe"
  ],
  "therapistProfileId": 5
}
```

### 4.2 Refresh Token Claims (Opaque / JWS)
```json
{
  "iss": "physiocare",
  "sub": "12",
  "aud": "physiocare-client",
  "iat": 1702200000,
  "exp": 1702786400,
  "jti": "refresh-uuid-v4",
  "tokenType": "REFRESH",
  "rememberMe": false
}
```

### 4.3 Token Configuration
| Parameter | Value | Config Key |
| :--- | :--- | :--- |
| Access Token TTL | 15 minutes (900s) | `app.security.jwt.access-token-ttl-minutes` |
| Refresh Token TTL | 7 days (604800s) | `app.security.jwt.refresh-token-ttl-days` |
| Refresh Token TTL (Remember Me) | 30 days | Extended on `rememberMe=true` |
| Algorithm | HS256 | `app.security.jwt.secret` (min 256-bit) |
| Key Rotation | Manual via env var | `JWT_SECRET` |

---

## 5. Spring Security Configuration

### 5.1 Security Filter Chain
```java
@Bean
SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
    http
        .csrf(csrf -> csrf.disable())
        .sessionManagement(sm -> sm.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
        .authorizeHttpRequests(auth -> auth
            .requestMatchers("/api/v1/auth/**").permitAll()
            .requestMatchers("/api/v1/config/public").permitAll()
            .requestMatchers("/actuator/health").permitAll()
            .anyRequest().authenticated()
        )
        .oauth2ResourceServer(oauth2 -> oauth2.jwt(Customizer.withDefaults()))
        .addFilterBefore(jwtAuthenticationFilter(), UsernamePasswordAuthenticationFilter.class)
        .exceptionHandling(ex -> ex
            .authenticationEntryPoint((req, res, e) -> res.sendError(401, "Unauthorized"))
            .accessDeniedHandler((req, res, e) -> res.sendError(403, "Forbidden"))
        );
    return http.build();
}
```

### 5.2 JWT Authentication Filter
```java
@Component
@RequiredArgsConstructor
public class JwtAuthenticationFilter extends OncePerRequestFilter {
    private final JwtTokenProvider tokenProvider;
    private final UserDetailsService userDetailsService;

    @Override
    protected void doFilterInternal(HttpServletRequest request, 
                                    HttpServletResponse response, 
                                    FilterChain filterChain) {
        String token = extractToken(request);
        if (token != null && tokenProvider.validateToken(token)) {
            Authentication auth = tokenProvider.getAuthentication(token);
            SecurityContextHolder.getContext().setAuthentication(auth);
        }
        filterChain.doFilter(request, response);
    }
}
```

### 5.3 Method Security Expression Handlers
```java
@Bean
MethodSecurityExpressionHandler methodSecurityExpressionHandler() {
    DefaultMethodSecurityExpressionHandler handler = new DefaultMethodSecurityExpressionHandler();
    handler.setPermissionEvaluator(customPermissionEvaluator());
    return handler;
}
```

---

## 6. Password Policy & Hashing

| Rule | Value | Implementation |
| :--- | :--- | :--- |
| Algorithm | BCrypt (cost 12) | `BCryptPasswordEncoder(12)` |
| Min Length | 8 | `@Size(min = 8)` |
| Require Uppercase | Yes | Custom validator |
| Require Lowercase | Yes | Custom validator |
| Require Digit | Yes | Custom validator |
| Require Special Char | Yes | Custom validator |
| Prevent Reuse | Last 5 passwords | `password_history` table |
| Max Age | 90 days (optional) | Configurable |
| Lockout Threshold | 5 failed attempts | `LoginAttemptService` |
| Lockout Duration | 15 minutes | Cache-based (Redis/Caffeine) |

---

## 7. Refresh Token Rotation & Replay Protection

### 7.1 Rotation Flow
```
1. Client sends refresh_token (RT_1)
2. Server validates RT_1 (not expired, not blacklisted, matches user)
3. Server BLACKLISTS RT_1 (stores JTI in revoked_tokens table with expiry)
4. Server issues NEW access_token (AT_2) + NEW refresh_token (RT_2)
5. Client stores RT_2, discards RT_1
```

### 7.2 Replay Attack Mitigation
- **One-time use:** Each refresh token valid for exactly ONE rotation
- **JTI Tracking:** `revoked_tokens` table stores used JTI with TTL = refresh token TTL
- **Concurrent Detection:** If same refresh token used twice → revoke ALL user tokens → force re-login

```sql
CREATE TABLE revoked_tokens (
    id BIGSERIAL PRIMARY KEY,
    jti VARCHAR(255) NOT NULL UNIQUE,
    user_id BIGINT NOT NULL,
    revoked_at TIMESTAMP DEFAULT NOW(),
    expires_at TIMESTAMP NOT NULL
);
CREATE INDEX idx_revoked_tokens_user ON revoked_tokens(user_id);
```

---

## 8. Frontend Integration (React)

### 8.1 Axios Interceptor Pattern
```typescript
// api/client.ts
const api = axios.create({ baseURL: '/api/v1' });

// Request: Attach access token
api.interceptors.request.use(config => {
  const accessToken = tokenStore.getAccessToken();
  if (accessToken) config.headers.Authorization = `Bearer ${accessToken}`;
  return config;
});

// Response: Handle 401 → Refresh → Retry
let isRefreshing = false;
let failedQueue: Array<{resolve: Function, reject: Function}> = [];

api.interceptors.response.use(
  res => res,
  async error => {
    const originalRequest = error.config;
    if (error.response?.status === 401 && !originalRequest._retry) {
      if (isRefreshing) {
        return new Promise((resolve, reject) => {
          failedQueue.push({ resolve, reject });
        }).then(token => {
          originalRequest.headers.Authorization = `Bearer ${token}`;
          return api(originalRequest);
        });
      }
      
      originalRequest._retry = true;
      isRefreshing = true;
      
      try {
        const { data } = await authApi.refresh({ refreshToken: tokenStore.getRefreshToken() });
        tokenStore.setTokens(data.accessToken, data.refreshToken);
        processQueue(null, data.accessToken);
        return api(originalRequest);
      } catch (refreshError) {
        processQueue(refreshError, null);
        tokenStore.clear();
        router.navigate('/login');
        return Promise.reject(refreshError);
      } finally {
        isRefreshing = false;
      }
    }
    return Promise.reject(error);
  }
);
```

### 8.2 Token Storage (Security)
```typescript
// Secure storage: HttpOnly cookies preferred, fallback to memory + sessionStorage
const tokenStore = {
  getAccessToken: () => Cookies.get('access_token') || sessionStorage.getItem('access_token'),
  getRefreshToken: () => Cookies.get('refresh_token'), // HttpOnly cookie only
  setTokens: (access, refresh) => {
    Cookies.set('access_token', access, { secure: true, sameSite: 'strict' });
    Cookies.set('refresh_token', refresh, { secure: true, sameSite: 'strict', httpOnly: true });
    sessionStorage.setItem('access_token', access); // Backup for SSR
  },
  clear: () => {
    Cookies.remove('access_token');
    Cookies.remove('refresh_token');
    sessionStorage.removeItem('access_token');
  }
};
```

---

## 9. Admin Impersonation (Audit-Critical)

### 9.1 Endpoint
```
POST /api/v1/auth/impersonate/{targetUserId}
Authorization: Bearer <admin_access_token>
```

### 9.2 Response
```json
{
  "accessToken": "eyJhbGciOiJIUzI1NiJ9...",
  "refreshToken": "dGhpcyBpcyBhIHJlZnJl...",
  "tokenType": "Bearer",
  "expiresIn": 900,
  "user": { ...targetUserProfile... },
  "impersonation": {
    "originalAdminId": 1,
    "originalAdminEmail": "admin@clinic.com",
    "startedAt": "2026-12-10T10:30:00Z"
  }
}
```

### 9.3 Audit Log Entry (Auto-created)
```sql
INSERT INTO audit_logs (action, actor_id, target_id, metadata, created_at)
VALUES ('IMPERSONATE_START', 1, 12, '{"original_admin": 1, "target_user": 12}', NOW());
```

### 9.4 Exit Impersonation
```
POST /api/v1/auth/impersonate/exit
```
Returns original admin's tokens.

---

## 10. Rate Limiting (Login Endpoint)

| Limit | Window | Key | Response |
| :--- | :--- | :--- | :--- |
| 5 attempts | 15 minutes | IP + Email | `429 Too Many Requests` |
| 20 attempts | 1 hour | IP | `429 Too Many Requests` |

Implementation: `Bucket4j` or Spring Cloud Gateway rate limiter.
