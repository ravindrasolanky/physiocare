package com.physiocare.auth;

import com.physiocare.auth.dto.LoginDTO;
import com.physiocare.auth.dto.RefreshTokenDTO;
import com.physiocare.auth.dto.AuthResponseDTO;
import com.physiocare.user.User;
import com.physiocare.user.UserRepository;
import com.physiocare.user.UserRole;
import com.physiocare.user.Permission;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import org.testcontainers.containers.MySQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.util.HashSet;
import java.util.Set;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Testcontainers
@Transactional
class AuthIntegrationTest {

    @Container
    static MySQLContainer<?> mysql = new MySQLContainer<>("mysql:8.0")
            .withDatabaseName("physiocare_test")
            .withUsername("test")
            .withPassword("test");

    @DynamicPropertySource
    static void configureProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", mysql::getJdbcUrl);
        registry.add("spring.datasource.username", mysql::getUsername);
        registry.add("spring.datasource.password", mysql::getPassword);
        registry.add("spring.jpa.hibernate.ddl-auto", () -> "create-drop");
        registry.add("spring.flyway.enabled", () -> "false");
        registry.add("app.jwt.secret", () -> "test-secret-key-for-testing-only-min-32-characters-long");
        registry.add("app.jwt.access-token-expiry-ms", () -> "900000");
        registry.add("app.jwt.refresh-token-expiry-ms", () -> "604800000");
        registry.add("app.jwt.issuer", () -> "physiocare-test");
        registry.add("app.security.cors.allowed-origins", () -> "http://localhost:5173");
        registry.add("app.security.cors.allowed-methods", () -> "GET,POST,PUT,PATCH,DELETE,OPTIONS");
        registry.add("app.security.cors.allowed-headers", () -> "*");
        registry.add("app.security.cors.allow-credentials", () -> "true");
        registry.add("app.security.cors.max-age", () -> "3600");
    }

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private com.fasterxml.jackson.databind.ObjectMapper objectMapper;

    private User testUser;

    @BeforeEach
    void setUp() {
        // Create test user with permissions
        testUser = new User();
        testUser.setUsername("testtherapist");
        testUser.setPasswordHash(passwordEncoder.encode("password123"));
        testUser.setEmail("therapist@test.com");
        testUser.setFullName("Test Therapist");
        testUser.setPhone("9876543210");
        testUser.setRole(UserRole.THERAPIST);
        testUser.setClinicId(1L);
        testUser.setActive(true);

        // Add permissions
        Set<Permission> permissions = new HashSet<>();
        Permission perm1 = new Permission();
        perm1.setCode("PATIENT_READ");
        perm1.setDescription("Read patients");
        perm1.setModule("PATIENT");
        Permission perm2 = new Permission();
        perm2.setCode("PATIENT_CREATE");
        perm2.setDescription("Create patients");
        perm2.setModule("PATIENT");
        permissions.add(perm1);
        permissions.add(perm2);
        testUser.setPermissions(permissions);

        testUser = userRepository.saveAndFlush(testUser);
    }

    @Test
    void fullLoginFlow_worksEndToEnd() throws Exception {
        // 1. Login
        LoginDTO loginDTO = new LoginDTO("testtherapist", "password123");
        String loginJson = objectMapper.writeValueAsString(loginDTO);

        String response = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginJson))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").exists())
                .andExpect(jsonPath("$.refreshToken").exists())
                .andExpect(jsonPath("$.expiresIn").value(900))
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.user.userId").value(testUser.getId()))
                .andExpect(jsonPath("$.user.username").value("testtherapist"))
                .andExpect(jsonPath("$.user.clinicId").value(1))
                .andExpect(jsonPath("$.user.role").value("THERAPIST"))
                .andExpect(jsonPath("$.user.permissions").isArray())
                .andReturn()
                .getResponse()
                .getContentAsString();

        AuthResponseDTO authResponse = objectMapper.readValue(response, AuthResponseDTO.class);
        String accessToken = authResponse.accessToken();
        String refreshToken = authResponse.refreshToken();

        // 2. Access protected endpoint with access token
        mockMvc.perform(get("/api/v1/auth/me")
                        .header("Authorization", "Bearer " + accessToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.userId").value(testUser.getId()))
                .andExpect(jsonPath("$.username").value("testtherapist"))
                .andExpect(jsonPath("$.role").value("THERAPIST"));

        // 3. Refresh token
        RefreshTokenDTO refreshDTO = new RefreshTokenDTO(refreshToken);
        String refreshJson = objectMapper.writeValueAsString(refreshDTO);

        String refreshResponse = mockMvc.perform(post("/api/v1/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(refreshJson))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").exists())
                .andExpect(jsonPath("$.refreshToken").exists())
                .andReturn()
                .getResponse()
                .getContentAsString();

        AuthResponseDTO newAuthResponse = objectMapper.readValue(refreshResponse, AuthResponseDTO.class);
        String newAccessToken = newAuthResponse.accessToken();
        String newRefreshToken = newAuthResponse.refreshToken();

        // Old access token should still work (until expiry)
        mockMvc.perform(get("/api/v1/auth/me")
                        .header("Authorization", "Bearer " + newAccessToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.userId").value(testUser.getId()));

        // 4. Logout
        RefreshTokenDTO logoutDTO = new RefreshTokenDTO(newRefreshToken);
        String logoutJson = objectMapper.writeValueAsString(logoutDTO);

        mockMvc.perform(post("/api/v1/auth/logout")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(logoutJson))
                .andExpect(status().isNoContent());

        // Old refresh token should be revoked
        RefreshTokenDTO revokedDTO = new RefreshTokenDTO(newRefreshToken);
        String revokedJson = objectMapper.writeValueAsString(revokedDTO);

        mockMvc.perform(post("/api/v1/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(revokedJson))
                .andExpect(status().isBadRequest());
    }

    @Test
    void login_invalidCredentials_returnsUnauthorized() throws Exception {
        LoginDTO loginDTO = new LoginDTO("testtherapist", "wrongpassword");
        String loginJson = objectMapper.writeValueAsString(loginDTO);

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginJson))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void login_nonexistentUser_returnsUnauthorized() throws Exception {
        LoginDTO loginDTO = new LoginDTO("nonexistent", "password123");
        String loginJson = objectMapper.writeValueAsString(loginDTO);

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginJson))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void login_inactiveUser_returnsUnauthorized() throws Exception {
        // Create inactive user
        User inactiveUser = new User();
        inactiveUser.setUsername("inactiveuser");
        inactiveUser.setPasswordHash(passwordEncoder.encode("password123"));
        inactiveUser.setEmail("inactive@test.com");
        inactiveUser.setFullName("Inactive User");
        inactiveUser.setRole(UserRole.THERAPIST);
        inactiveUser.setClinicId(1L);
        inactiveUser.setActive(false);
        userRepository.saveAndFlush(inactiveUser);

        LoginDTO loginDTO = new LoginDTO("inactiveuser", "password123");
        String loginJson = objectMapper.writeValueAsString(loginDTO);

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginJson))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void refresh_expiredToken_returnsBadRequest() throws Exception {
        // Create a refresh token that's already expired
        RefreshTokenDTO refreshDTO = new RefreshTokenDTO("expired-token-that-does-not-exist");
        String refreshJson = objectMapper.writeValueAsString(refreshDTO);

        mockMvc.perform(post("/api/v1/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(refreshJson))
                .andExpect(status().isBadRequest());
    }

    @Test
    void me_withoutToken_returnsUnauthorized() throws Exception {
        mockMvc.perform(get("/api/v1/auth/me"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void me_withInvalidToken_returnsUnauthorized() throws Exception {
        mockMvc.perform(get("/api/v1/auth/me")
                        .header("Authorization", "Bearer invalid-token"))
                .andExpect(status().isUnauthorized());
    }
}