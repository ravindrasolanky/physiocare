# JWT Debugging Session Handoff

**Date**: 2026-12-14  
**Session**: PhysioCare Spring Boot 4.x Backend JWT Authentication Debugging

---

## 1. PROBLEM

**Primary Issue**: `GET /api/v1/auth/me` fails with:
```
SignatureException - JWT signature does not match locally computed signature
```

**Observation**: The patient-create API (`POST /api/v1/patients`) reportedly works with the "same token" — **this needs confirmation** whether it is actually the same token being used for both endpoints, or if the token is being regenerated/refresh between requests.

---

## 2. CONFIRMED FACTS

| # | Fact | Evidence |
|---|------|----------|
| 1 | All 40 backend unit/integration tests pass | `./mvnw test` - 6 AuthControllerTest + 19 PatientControllerTest + 15 PatientServiceTest = 40 passing |
| 2 | JWT self-validation in `@PostConstruct` passes | Debug logs show "Self-validation: Token generated and validated successfully in Spring context" |
| 3 | Backend starts successfully on port 8089 | Server logs show "Started PhysiocareApplication" |
| 4 | Frontend dev server runs on port 5173 with proxy to 8089 | Vite config shows proxy `/api/**` → `http://localhost:8089` |
| 5 | JWT secret comes from `${JWT_SECRET}` env var with fallback | `application.yml:96` - `secret: ${JWT_SECRET:change-me-in-production-min-32-characters-long-secret-key}` |
| 6 | Test profile uses different secret/issuer | `application-test.yml:35-38` - secret="test-secret-key-for-testing-only-min-32-characters-long", issuer="physiocare-test" |
| 7 | `JwtTokenProvider.init()` creates `SecretKey` once at startup | `Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8))` |
| 8 | Same `key` instance used for both `generateToken()` and `validateToken()` | Both methods reference `this.key` field |
| 9 | Debug logging added to track `key.hashCode()` in generation vs validation | `JwtTokenProvider.java:93` and `:114-115` |

---

## 3. RULED OUT

| Hypothesis | Evidence Against |
|------------|------------------|
| Different `SecretKey` instances for sign vs verify | Same `this.key` field used in both methods; `@PostConstruct` only runs once |
| Wrong JWT library version causing API mismatch | Tests pass using jjwt 0.12.6 (jjwt-api, jjwt-impl, jjwt-jackson) |
| Token expiration causing signature error | Error is `SignatureException` not `ExpiredJwtException` |
| CORS preflight stripping Authorization header | Filter logs show `AuthHeader: Bearer ***` present |
| Filter not executing for `/api/v1/auth/me` | Filter logs show request URI + method + origin for all requests |
| Multiple `JwtTokenProvider` bean instances | Spring creates single bean by default; no `@Scope("prototype")` |

---

## 4. UNVERIFIED GUESSES

| Guess | Status |
|-------|--------|
| "Same token" used for patient-create and /me | **UNVERIFIED** - Need to compare actual token strings from network tab |
| Token modified by frontend between requests | **UNVERIFIED** - Frontend uses Axios interceptor + Zustand store |
| Key hashCode differs between generation and validation contexts | **UNVERIFIED** - Need to capture debug logs from actual UI request flow |
| Refresh token flow generates new access token with different key | **UNVERIFIED** - Refresh endpoint calls `jwtTokenProvider.generateToken()` again |
| Environment variable `JWT_SECRET` not loaded in runtime but works in tests | **UNVERIFIED** - Fallback secret used in application.yml |

---

## 5. CHANGES MADE

| File | Change | Status |
|------|--------|--------|
| `JwtTokenProvider.java` | Added debug logging: `key.hashCode()`, `token.length()`, `authorities.size()` in `generateToken()` (line 93) | **KEEP** - Essential for debugging |
| `JwtTokenProvider.java` | Added debug logging: `key.hashCode()`, `token.length()`, `tokenStart` in `validateToken()` (lines 114-115) | **KEEP** - Essential for debugging |
| `JwtTokenProvider.java` | Added self-validation in `@PostConstruct` (lines 43-68) | **KEEP** - Confirms key works in Spring context |
| `JwtTokenProvider.java` | Added null-check re-init in `validateToken()` (lines 109-112) | **KEEP** - Safety net |
| `JwtAuthenticationFilter.java` | Added debug logging: URI, method, origin, auth header presence (lines 43-45) | **KEEP** - Essential for debugging |
| `application.yml` | Logging level `com.physiocare: DEBUG`, `org.springframework.security: DEBUG` | **KEEP** - Required for debug output |

---

## 6. KEY FILES

| File | Role |
|------|------|
| `src/main/java/com/physiocare/security/SecurityConfig.java` | Security filter chain, CORS config, stateless session, method security |
| `src/main/java/com/physiocare/security/JwtAuthenticationFilter.java` | `OncePerRequestFilter` - extracts Bearer token, validates via `JwtTokenProvider`, sets `Authentication` in `SecurityContextHolder` |
| `src/main/java/com/physiocare/security/JwtTokenProvider.java` | Core JWT logic: `generateToken()`, `validateToken()`, `getClaims()`, `getAuthorities()`, `getUsername()` - uses single `SecretKey` from `@PostConstruct` |
| `src/main/java/com/physiocare/security/JwtProperties.java` | `@ConfigurationProperties(prefix="app.jwt")` - binds secret, expiry, issuer |
| `src/main/java/com/physiocare/auth/AuthController.java` | `/login` → generates access+refresh tokens, `/refresh` → rotates tokens, `/me` → returns current user from `Authentication` principal |
| `src/main/resources/application.yml` | JWT config: `app.jwt.secret`, `access-token-expiry-ms: 900000`, `refresh-token-expiry-ms: 604800000`, `issuer: physiocare` |
| `src/main/java/com/physiocare/user/CustomUserDetailsService.java` | Loads user + permissions from DB, creates `CustomUserDetails` with authorities |
| `src/main/java/com/physiocare/security/CustomUserDetails.java` | Implements `UserDetails` - holds userId, clinicId, role, permissions as `GrantedAuthority` |

---

## 7. CURRENT STATE

| Component | Status |
|-----------|--------|
| Backend tests (40) | ✅ All pass |
| Backend startup | ✅ Starts on port 8089 |
| Frontend dev server | ✅ Runs on port 5173 |
| Login (`POST /api/v1/auth/login`) | ⚠️ **UNTESTED FROM UI** - Works in tests |
| Token refresh (`POST /api/v1/auth/refresh`) | ⚠️ **UNTESTED FROM UI** - Works in tests |
| Patient create (`POST /api/v1/patients`) | ⚠️ **REPORTED WORKING** - Needs token verification |
| Get current user (`GET /api/v1/auth/me`) | ❌ **FAILS** - SignatureException |

### How to Reproduce
1. Start backend: `cd app/backend && ./mvnw spring-boot:run`
2. Start frontend: `cd app/frontend && npm run dev`
3. Open `http://localhost:5173`
4. Login with `admin` / `admin123`
5. Observe network tab:
   - `POST /api/v1/auth/login` → returns `accessToken`, `refreshToken`
   - `GET /api/v1/auth/me` → **401 SignatureException**
   - `POST /api/v1/patients` → **reportedly 200 OK** (verify token same?)

---

## 8. NEXT STEPS (Priority Order)

### Step 1: Capture Debug Logs from Actual UI Request Flow
**Action**: Start backend with debug logging, perform login from UI, capture full console output showing:
- `key.hashCode()` during token generation (login)
- `key.hashCode()` during token validation (/me)
- `key.hashCode()` during token validation (/patients if it works)
- Compare all three hashCodes

**Expected**: If hashCodes differ → multiple `JwtTokenProvider` instances or key re-initialization. If same → token itself is corrupted/modified.

### Step 2: Verify "Same Token" Claim
**Action**: In browser DevTools Network tab, copy the `Authorization: Bearer <token>` header from:
- Successful `POST /api/v1/patients` request
- Failed `GET /api/v1/auth/me` request
- Compare token strings character-by-character

**Expected**: If different → frontend refreshing token between requests. If same → validation logic issue.

### Step 3: Test /me Endpoint Directly with Known-Good Token
**Action**: 
1. Login via `curl` or Postman to get a fresh token
2. Use that exact token to call `GET /api/v1/auth/me`
3. Use same token to call `POST /api/v1/patients`
4. Compare results

**Command**:
```bash
# Get token
TOKEN=$(curl -s -X POST http://localhost:8089/api/v1/auth/login \
  -H "Content-Type: application/json" \
  -d '{"username":"admin","password":"admin123"}' | jq -r .accessToken)

# Test /me
curl -v -H "Authorization: Bearer $TOKEN" http://localhost:8089/api/v1/auth/me

# Test patients
curl -v -H "Authorization: Bearer $TOKEN" http://localhost:8089/api/v1/patients
```

**Expected**: Isolates frontend from backend — if both work via curl, issue is frontend token handling.

---

## 9. ADDITIONAL INVESTIGATION PATHS (If Steps 1-3 Don't Reveal Root Cause)

| Path | Description |
|------|-------------|
| Check `CustomUserDetailsService` loading different user | If `/me` loads user from token username but that user's permissions changed |
| Verify `CustomUserDetails.getAuthorities()` consistency | Token contains authorities at generation time; validation doesn't re-check DB |
| Check for multiple security filter chains | Only one `SecurityFilterChain` bean defined in `SecurityConfig` |
| Verify `JwtAuthenticationEntryPoint` not interfering | Returns 401 with Problem Details; shouldn't affect valid tokens |
| Test with minimal permissions set | Large token (~1833 chars) may have encoding issues — test with fewer permissions |

---

## 10. ENVIRONMENT

- **Backend**: Spring Boot 4.x, Java 21, Maven
- **Frontend**: React 19, TypeScript, Vite (SWC), Tailwind CSS v4
- **Database**: PostgreSQL 16 (Testcontainers for tests)
- **JWT**: jjwt 0.12.6 (HS256)
- **Ports**: Backend 8089, Frontend 5173 (proxy → 8089)

---

**End of Handoff** — Resume from Step 1.