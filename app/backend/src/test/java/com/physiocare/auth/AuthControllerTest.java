package com.physiocare.auth;

import com.physiocare.security.SecurityConfig;
import com.physiocare.security.CustomAccessDeniedHandler;
import com.physiocare.security.CustomUserDetails;
import com.physiocare.security.JwtAuthenticationEntryPoint;
import com.physiocare.security.JwtTokenProvider;
import com.physiocare.user.CustomUserDetailsService;
import com.physiocare.user.User;
import com.physiocare.user.UserRepository;
import com.physiocare.user.UserRole;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import java.util.Optional;
import java.util.Set;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(AuthController.class)
@Import({SecurityConfig.class, JwtAuthenticationEntryPoint.class, CustomAccessDeniedHandler.class, com.physiocare.config.JacksonConfig.class, com.physiocare.exception.GlobalExceptionHandler.class, AuthControllerTest.TestConfig.class})
@ActiveProfiles("test")
class AuthControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AuthenticationManager authenticationManager;

    @MockitoBean
    private JwtTokenProvider jwtTokenProvider;

    @MockitoBean
    private RefreshTokenService refreshTokenService;

    @MockitoBean
    private CustomUserDetailsService userDetailsService;

    @MockitoBean
    private UserRepository userRepository;

    private final RefreshToken refreshToken = org.mockito.Mockito.mock(RefreshToken.class);

    private final User user = org.mockito.Mockito.mock(User.class);

    @TestConfiguration
    static class TestConfig {
        @Bean
        @Primary
        public UserRepository userRepository() {
            return org.mockito.Mockito.mock(UserRepository.class);
        }
    }

    @Test
    void login_validCredentials_returnsAuthResponse() throws Exception {
        // Given
        String accessToken = "access-token-123";
        String refreshTokenStr = "refresh-token-123";

        CustomUserDetails userDetails = new CustomUserDetails(
                1L, "testuser", "password", 1L, "THERAPIST",
                Set.of("PATIENT_READ", "PATIENT_CREATE"), true
        );

        when(authenticationManager.authenticate(any(UsernamePasswordAuthenticationToken.class)))
                .thenReturn(new UsernamePasswordAuthenticationToken(userDetails, null, userDetails.getAuthorities()));
        when(jwtTokenProvider.generateToken(any(CustomUserDetails.class))).thenReturn(accessToken);
        when(jwtTokenProvider.getAccessTokenExpiryMs()).thenReturn(900000L);
        when(refreshTokenService.createRefreshToken(1L)).thenReturn(refreshTokenStr);

        // When/Then
        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"testuser\",\"password\":\"password123\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").value(accessToken))
                .andExpect(jsonPath("$.refreshToken").value(refreshTokenStr))
                .andExpect(jsonPath("$.expiresIn").value(900))
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.user.userId").value(1))
                .andExpect(jsonPath("$.user.username").value("testuser"))
                .andExpect(jsonPath("$.user.clinicId").value(1))
                .andExpect(jsonPath("$.user.role").value("THERAPIST"))
                .andExpect(jsonPath("$.user.permissions").isArray());

        verify(authenticationManager).authenticate(any(UsernamePasswordAuthenticationToken.class));
        verify(jwtTokenProvider).generateToken(any(CustomUserDetails.class));
        verify(refreshTokenService).createRefreshToken(1L);
    }

    @Test
    void login_invalidCredentials_returnsUnauthorized() throws Exception {
        // Given
        when(authenticationManager.authenticate(any(UsernamePasswordAuthenticationToken.class)))
                .thenThrow(new org.springframework.security.authentication.BadCredentialsException("Bad credentials"));

        // When/Then
        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"testuser\",\"password\":\"wrongpassword\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void refresh_validToken_returnsNewAuthResponse() throws Exception {
        // Given
        String newAccessToken = "new-access-token-123";
        String newRefreshToken = "new-refresh-token-123";

        when(user.getUsername()).thenReturn("testuser");
        when(refreshToken.getUser()).thenReturn(user);
        when(refreshTokenService.verifyAndRotate("old-refresh-token")).thenReturn(refreshToken);
        when(userDetailsService.loadUserByUsername("testuser")).thenReturn(
                new CustomUserDetails(1L, "testuser", "password", 1L, "THERAPIST",
                        Set.of("PATIENT_READ", "PATIENT_CREATE"), true)
        );
        when(jwtTokenProvider.generateToken(any(CustomUserDetails.class))).thenReturn(newAccessToken);
        when(jwtTokenProvider.getAccessTokenExpiryMs()).thenReturn(900000L);
        when(refreshTokenService.createRefreshToken(1L)).thenReturn(newRefreshToken);

        // When/Then
        mockMvc.perform(post("/api/v1/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"refreshToken\":\"old-refresh-token\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").value(newAccessToken))
                .andExpect(jsonPath("$.refreshToken").value(newRefreshToken))
                .andExpect(jsonPath("$.expiresIn").value(900))
                .andExpect(jsonPath("$.tokenType").value("Bearer"));

        verify(refreshTokenService).verifyAndRotate("old-refresh-token");
        verify(userDetailsService).loadUserByUsername("testuser");
        verify(jwtTokenProvider).generateToken(any(CustomUserDetails.class));
        verify(refreshTokenService).createRefreshToken(1L);
    }

    @Test
    void refresh_invalidToken_returnsBadRequest() throws Exception {
        // Given
        when(refreshTokenService.verifyAndRotate("invalid-token"))
                .thenThrow(new IllegalArgumentException("Invalid refresh token"));

        // When/Then
        mockMvc.perform(post("/api/v1/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"refreshToken\":\"invalid-token\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void logout_validToken_returnsNoContent() throws Exception {
        // Given
        doNothing().when(refreshTokenService).revoke("refresh-token-123");

        // When/Then
        mockMvc.perform(post("/api/v1/auth/logout")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"refreshToken\":\"refresh-token-123\"}"))
                .andExpect(status().isNoContent());

        verify(refreshTokenService).revoke("refresh-token-123");
    }

    @Test
    void me_authenticatedUser_returnsUserInfo() throws Exception {
        // Given
        CustomUserDetails userDetails = new CustomUserDetails(
                1L, "testuser", "password", 1L, "THERAPIST",
                Set.of("PATIENT_READ", "PATIENT_CREATE"), true
        );
        when(userDetailsService.loadUserByUsername("testuser")).thenReturn(userDetails);

        // When/Then - use SecurityMockMvcRequestPostProcessors.user() with CustomUserDetails
        mockMvc.perform(get("/api/v1/auth/me")
                        .with(SecurityMockMvcRequestPostProcessors.user(userDetails)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.userId").value(1))
                .andExpect(jsonPath("$.username").value("testuser"))
                .andExpect(jsonPath("$.clinicId").value(1))
                .andExpect(jsonPath("$.role").value("THERAPIST"))
                .andExpect(jsonPath("$.permissions").isArray());
    }
}