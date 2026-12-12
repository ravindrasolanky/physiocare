# Spring Boot Security - Spring Security 7, JWT, Method Security

## Overview

This skill defines security conventions for the PhysioCare Spring Boot 4.x application using Spring Security 7 with JWT authentication and method-level authorization via `@PreAuthorize`.

## Security Architecture

### Filter Chain Configuration

```java
@Configuration
@EnableWebSecurity
@EnableMethodSecurity(prePostEnabled = true, securedEnabled = true, jsr250Enabled = true)
@RequiredArgsConstructor
public class SecurityConfig {

    private final JwtAuthenticationFilter jwtAuthenticationFilter;
    private final JwtAuthenticationEntryPoint jwtAuthenticationEntryPoint;
    private final CustomAccessDeniedHandler accessDeniedHandler;

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
            .csrf(csrf -> csrf.disable())
            .cors(cors -> cors.configurationSource(corsConfigurationSource()))
            .sessionManagement(session -> session
                .sessionCreationPolicy(SessionCreationPolicy.STATELESS)
            )
            .exceptionHandling(ex -> ex
                .authenticationEntryPoint(jwtAuthenticationEntryPoint)
                .accessDeniedHandler(accessDeniedHandler)
            )
            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/api/v1/auth/**").permitAll()
                .requestMatchers("/actuator/health", "/actuator/info").permitAll()
                .requestMatchers("/v3/api-docs/**", "/swagger-ui/**", "/swagger-ui.html").permitAll()
                .anyRequest().authenticated()
            )
            .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration config = new CorsConfiguration();
        config.setAllowedOrigins(List.of("http://localhost:5173", "https://app.physiocare.com"));
        config.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        config.setAllowedHeaders(List.of("*"));
        config.setAllowCredentials(true);
        config.setMaxAge(3600L);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config);
        return source;
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder(12);
    }

    @Bean
    public AuthenticationManager authenticationManager(
            AuthenticationConfiguration config) throws Exception {
        return config.getAuthenticationManager();
    }
}
```

### JWT Token Provider

```java
@Component
@RequiredArgsConstructor
public class JwtTokenProvider {

    private final JwtProperties jwtProperties;
    private final Key key;

    @PostConstruct
    public void init() {
        this.key = Keys.hmacShaKeyFor(jwtProperties.getSecret().getBytes(StandardCharsets.UTF_8));
    }

    public String generateToken(UserDetails userDetails) {
        Map<String, Object> claims = new HashMap<>();
        claims.put("authorities", userDetails.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .collect(Collectors.toList()));
        claims.put("userId", ((CustomUserDetails) userDetails).getUserId());
        claims.put("clinicId", ((CustomUserDetails) userDetails).getClinicId());

        return Jwts.builder()
                .setClaims(claims)
                .setSubject(userDetails.getUsername())
                .setIssuedAt(new Date())
                .setExpiration(new Date(System.currentTimeMillis() + jwtProperties.getAccessTokenExpiryMs()))
                .signWith(key, SignatureAlgorithm.HS256)
                .compact();
    }

    public String generateRefreshToken(UserDetails userDetails) {
        return Jwts.builder()
                .setSubject(userDetails.getUsername())
                .setIssuedAt(new Date())
                .setExpiration(new Date(System.currentTimeMillis() + jwtProperties.getRefreshTokenExpiryMs()))
                .signWith(key, SignatureAlgorithm.HS256)
                .compact();
    }

    public boolean validateToken(String token) {
        try {
            Jwts.parserBuilder().setSigningKey(key).build().parseClaimsJws(token);
            return true;
        } catch (JwtException | IllegalArgumentException e) {
            return false;
        }
    }

    public Claims getClaims(String token) {
        return Jwts.parserBuilder()
                .setSigningKey(key)
                .build()
                .parseClaimsJws(token)
                .getBody();
    }

    public String getUsername(String token) {
        return getClaims(token).getSubject();
    }

    public List<String> getAuthorities(String token) {
        return getClaims(token).get("authorities", List.class);
    }

    public Long getUserId(String token) {
        return getClaims(token).get("userId", Long.class);
    }

    public Long getClinicId(String token) {
        return getClaims(token).get("clinicId", Long.class);
    }
}
```

### JWT Authentication Filter

```java
@Component
@RequiredArgsConstructor
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final JwtTokenProvider jwtTokenProvider;
    private final CustomUserDetailsService userDetailsService;

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        String authHeader = request.getHeader("Authorization");

        if (authHeader != null && authHeader.startsWith("Bearer ")) {
            String token = authHeader.substring(7);

            if (jwtTokenProvider.validateToken(token)) {
                String username = jwtTokenProvider.getUsername(token);
                UserDetails userDetails = userDetailsService.loadUserByUsername(username);

                UsernamePasswordAuthenticationToken authentication =
                        new UsernamePasswordAuthenticationToken(
                                userDetails,
                                null,
                                userDetails.getAuthorities()
                        );
                authentication.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
                SecurityContextHolder.getContext().setAuthentication(authentication);
            }
        }

        filterChain.doFilter(request, response);
    }
}
```

### Custom UserDetails

```java
public class CustomUserDetails implements UserDetails {

    private final Long userId;
    private final String username;
    private final String password;
    private final Long clinicId;
    private final Set<String> permissions;
    private final boolean enabled;

    public CustomUserDetails(User user) {
        this.userId = user.getId();
        this.username = user.getUsername();
        this.password = user.getPasswordHash();
        this.clinicId = user.getClinicId();
        this.permissions = user.getRole().getPermissions().stream()
                .map(Permission::getCode)
                .collect(Collectors.toSet());
        this.enabled = user.isActive();
    }

    public Long getUserId() { return userId; }
    public Long getClinicId() { return clinicId; }
    public Set<String> getPermissions() { return permissions; }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return permissions.stream()
                .map(SimpleGrantedAuthority::new)
                .collect(Collectors.toSet());
    }

    @Override public String getPassword() { return password; }
    @Override public String getUsername() { return username; }
    @Override public boolean isAccountNonExpired() { return true; }
    @Override public boolean isAccountNonLocked() { return true; }
    @Override public boolean isCredentialsNonExpired() { return true; }
    @Override public boolean isEnabled() { return enabled; }
}
```

### UserDetailsService

```java
@Service
@RequiredArgsConstructor
public class CustomUserDetailsService implements UserDetailsService {

    private final UserRepository userRepository;

    @Override
    @Transactional(readOnly = true)
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        User user = userRepository.findByUsernameAndActiveTrue(username)
                .orElseThrow(() -> new UsernameNotFoundException("User not found: " + username));
        return new CustomUserDetails(user);
    }
}
```

### Authentication Controller

```java
@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
@Tag(name = "Authentication", description = "Login, token refresh, logout")
public class AuthController {

    private final AuthenticationManager authenticationManager;
    private final JwtTokenProvider jwtTokenProvider;
    private final RefreshTokenService refreshTokenService;

    @PostMapping("/login")
    @Operation(summary = "User login")
    public ResponseEntity<AuthResponseDTO> login(@Valid @RequestBody LoginDTO loginDTO) {
        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(loginDTO.username(), loginDTO.password())
        );

        SecurityContextHolder.getContext().setAuthentication(authentication);
        CustomUserDetails userDetails = (CustomUserDetails) authentication.getPrincipal();

        String accessToken = jwtTokenProvider.generateToken(userDetails);
        String refreshToken = refreshTokenService.createRefreshToken(userDetails.getUserId());

        return ResponseEntity.ok(new AuthResponseDTO(
                accessToken,
                refreshToken,
                jwtTokenProvider.getAccessTokenExpiryMs() / 1000,
                "Bearer",
                new UserInfoDTO(
                        userDetails.getUserId(),
                        userDetails.getUsername(),
                        userDetails.getClinicId(),
                        userDetails.getAuthorities().stream()
                                .map(GrantedAuthority::getAuthority)
                                .collect(Collectors.toSet())
                )
        ));
    }

    @PostMapping("/refresh")
    @Operation(summary = "Refresh access token")
    public ResponseEntity<AuthResponseDTO> refresh(@Valid @RequestBody RefreshTokenDTO dto) {
        RefreshToken refreshToken = refreshTokenService.verifyAndRotate(dto.refreshToken());
        CustomUserDetails userDetails = (CustomUserDetails) 
            userDetailsService.loadUserByUsername(refreshToken.getUser().getUsername());

        String newAccessToken = jwtTokenProvider.generateToken(userDetails);
        String newRefreshToken = refreshTokenService.createRefreshToken(userDetails.getUserId());

        return ResponseEntity.ok(new AuthResponseDTO(
                newAccessToken,
                newRefreshToken,
                jwtTokenProvider.getAccessTokenExpiryMs() / 1000,
                "Bearer",
                // ... user info
        ));
    }

    @PostMapping("/logout")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "User logout")
    public ResponseEntity<Void> logout(@Valid @RequestBody RefreshTokenDTO dto) {
        refreshTokenService.revoke(dto.refreshToken());
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/me")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Get current user info")
    public ResponseEntity<UserInfoDTO> me(Authentication authentication) {
        CustomUserDetails userDetails = (CustomUserDetails) authentication.getPrincipal();
        return ResponseEntity.ok(new UserInfoDTO(
                userDetails.getUserId(),
                userDetails.getUsername(),
                userDetails.getClinicId(),
                userDetails.getAuthorities().stream()
                        .map(GrantedAuthority::getAuthority)
                        .collect(Collectors.toSet())
        ));
    }
}
```

## Method-Level Security

### Permission Mapping from Laravel Gates/Policies

| Laravel Gate/Policy | Spring Security Expression |
|---------------------|---------------------------|
| `Gate::allows('patient.create')` | `@PreAuthorize("hasAuthority('PATIENT_CREATE')")` |
| `$user->can('view', $patient)` | `@PreAuthorize("hasAuthority('PATIENT_READ') and @patientSecurity.canAccess(#id)")` |
| `Policy::viewAny(User::class)` | `@PreAuthorize("hasAuthority('PATIENT_READ')")` |
| `Policy::update(User::class, Patient::class)` | `@PreAuthorize("hasAuthority('PATIENT_UPDATE') and @patientSecurity.canAccess(#id)")` |

### Custom Security Expressions

```java
@Component("patientSecurity")
@RequiredArgsConstructor
public class PatientSecurity {

    private final PatientRepository patientRepository;

    public boolean canAccess(Long patientId) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        CustomUserDetails user = (CustomUserDetails) auth.getPrincipal();

        // Admin and Accountant can access all patients in their clinic
        if (user.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN") || a.getAuthority().equals("ROLE_ACCOUNTANT"))) {
            return patientRepository.existsByIdAndClinicId(patientId, user.getClinicId());
        }

        // Therapist can only access assigned patients
        if (user.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_THERAPIST"))) {
            return patientRepository.existsByIdAndAssignedTherapistId(patientId, user.getUserId());
        }

        // Receptionist can access all patients in clinic
        return patientRepository.existsByIdAndClinicId(patientId, user.getClinicId());
    }

    public boolean canViewFinancials(Long patientId) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        CustomUserDetails user = (CustomUserDetails) auth.getPrincipal();

        // Only Admin and Accountant can view financial data
        return user.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN") || a.getAuthority().equals("ROLE_ACCOUNTANT"));
    }
}
```

### Controller Method Security Examples

```java
@RestController
@RequestMapping("/api/v1/patients")
@RequiredArgsConstructor
public class PatientController {

    private final PatientService patientService;

    @GetMapping
    @PreAuthorize("hasAuthority('PATIENT_READ')")
    public ResponseEntity<Page<PatientListItemDTO>> list(
            @ParameterObject PatientFilterDTO filter,
            @ParameterObject Pageable pageable) {
        return ResponseEntity.ok(patientService.findAll(filter, pageable));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('PATIENT_READ') and @patientSecurity.canAccess(#id)")
    public ResponseEntity<PatientDTO> getById(@PathVariable Long id) {
        return ResponseEntity.ok(patientService.findById(id));
    }

    @GetMapping("/{id}/financials")
    @PreAuthorize("hasAuthority('PATIENT_READ') and @patientSecurity.canViewFinancials(#id)")
    public ResponseEntity<PatientFinancialsDTO> getFinancials(@PathVariable Long id) {
        return ResponseEntity.ok(patientService.getFinancials(id));
    }

    @PostMapping
    @PreAuthorize("hasAuthority('PATIENT_CREATE')")
    public ResponseEntity<PatientDTO> create(@Valid @RequestBody PatientCreateDTO dto) {
        return ResponseEntity.status(HttpStatus.CREATED).body(patientService.create(dto));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('PATIENT_UPDATE') and @patientSecurity.canAccess(#id)")
    public ResponseEntity<PatientDTO> update(@PathVariable Long id, @Valid @RequestBody PatientUpdateDTO dto) {
        return ResponseEntity.ok(patientService.update(id, dto));
    }
}
```

## Role & Permission Model

### Database Schema

```java
@Entity
@Table(name = "roles")
public class Role {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(unique = true, nullable = false, length = 50)
    private String code;  // ADMIN, THERAPIST, RECEPTIONIST, ACCOUNTANT, PATIENT

    @Column(nullable = false, length = 100)
    private String name;

    @ManyToMany(fetch = FetchType.EAGER)
    @JoinTable(
        name = "role_permissions",
        joinColumns = @JoinColumn(name = "role_id"),
        inverseJoinColumns = @JoinColumn(name = "permission_id")
    )
    private Set<Permission> permissions = new HashSet<>();
}

@Entity
@Table(name = "permissions")
public class Permission {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(unique = true, nullable = false, length = 100)
    private String code;  // PATIENT_CREATE, PATIENT_READ, etc.

    @Column(nullable = false, length = 200)
    private String description;

    @Column(length = 50)
    private String module;  // PATIENT, APPOINTMENT, BILLING, etc.
}
```

### Default Roles & Permissions

| Role | Permissions (50+) |
|------|-------------------|
| **ADMIN** | All permissions (`*`) |
| **THERAPIST** | PATIENT_READ (assigned), APPOINTMENT_READ/UPDATE (own), TREATMENT_SESSION_*, EXERCISE_PRESCRIPTION_*, EQUIPMENT_ASSIGN (self) |
| **RECEPTIONIST** | PATIENT_*, APPOINTMENT_*, INVOICE_READ, PAYMENT_CREATE/READ, PACKAGE_READ |
| **ACCOUNTANT** | PATIENT_READ (financials), INVOICE_*, PAYMENT_*, PACKAGE_*, REPORT_*, TAX_* |
| **PATIENT** | APPOINTMENT_READ (own), PRESCRIPTION_READ (own), INVOICE_READ (own), PAYMENT_READ (own) |

## Token Configuration

```yaml
app:
  jwt:
    secret: ${JWT_SECRET:change-me-in-production-min-32-chars}
    access-token-expiry-ms: 900000      # 15 minutes
    refresh-token-expiry-ms: 604800000  # 7 days
    issuer: physiocare
```

## Security Testing

```java
@WebMvcTest(PatientController.class)
@Import(SecurityConfig.class)
class PatientControllerSecurityTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private PatientService patientService;

    @Test
    @WithMockUser(authorities = "PATIENT_READ")
    void list_withReadPermission_returnsOk() throws Exception {
        mockMvc.perform(get("/api/v1/patients"))
                .andExpect(status().isOk());
    }

    @Test
    @WithMockUser(authorities = "PATIENT_CREATE")
    void create_withCreatePermission_returnsCreated() throws Exception {
        mockMvc.perform(post("/api/v1/patients")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isCreated());
    }

    @Test
    @WithMockUser(authorities = "WRONG_PERMISSION")
    void list_withoutReadPermission_returnsForbidden() throws Exception {
        mockMvc.perform(get("/api/v1/patients"))
                .andExpect(status().isForbidden());
    }

    @Test
    void list_withoutAuthentication_returnsUnauthorized() throws Exception {
        mockMvc.perform(get("/api/v1/patients"))
                .andExpect(status().isUnauthorized());
    }
}
```

## Password Policy

```java
@Component
public class PasswordPolicyValidator {

    public void validate(String rawPassword) {
        if (rawPassword.length() < 12) {
            throw new ValidationException("Password must be at least 12 characters");
        }
        if (!rawPassword.matches(".*[A-Z].*")) {
            throw new ValidationException("Password must contain uppercase letter");
        }
        if (!rawPassword.matches(".*[a-z].*")) {
            throw new ValidationException("Password must contain lowercase letter");
        }
        if (!rawPassword.matches(".*\\d.*")) {
            throw new ValidationException("Password must contain digit");
        }
        if (!rawPassword.matches(".*[!@#$%^&*].*")) {
            throw new ValidationException("Password must contain special character");
        }
    }
}
```

## Rate Limiting (Optional)

```java
@Configuration
public class RateLimitConfig {

    @Bean
    public RateLimiter loginRateLimiter() {
        return RateLimiter.create(5); // 5 requests per second
    }
}

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    private final RateLimiter loginRateLimiter;

    @PostMapping("/login")
    public ResponseEntity<AuthResponseDTO> login(@Valid @RequestBody LoginDTO dto) {
        if (!loginRateLimiter.tryAcquire()) {
            throw new RateLimitExceededException("Too many login attempts");
        }
        // ... login logic
    }
}
```
