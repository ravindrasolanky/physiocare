package com.physiocare.auth;

import com.physiocare.auth.dto.AuthResponseDTO;
import com.physiocare.auth.dto.LoginDTO;
import com.physiocare.auth.dto.RefreshTokenDTO;
import com.physiocare.auth.dto.UserInfoDTO;
import com.physiocare.security.CustomUserDetails;
import com.physiocare.security.JwtTokenProvider;
import com.physiocare.user.CustomUserDetailsService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/auth")
@Tag(name = "Authentication", description = "Login, token refresh, logout, and current user info")
public class AuthController {

    private final AuthenticationManager authenticationManager;
    private final JwtTokenProvider jwtTokenProvider;
    private final RefreshTokenService refreshTokenService;
    private final CustomUserDetailsService userDetailsService;

    public AuthController(AuthenticationManager authenticationManager,
                          JwtTokenProvider jwtTokenProvider,
                          RefreshTokenService refreshTokenService,
                          CustomUserDetailsService userDetailsService) {
        this.authenticationManager = authenticationManager;
        this.jwtTokenProvider = jwtTokenProvider;
        this.refreshTokenService = refreshTokenService;
        this.userDetailsService = userDetailsService;
    }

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
                        userDetails.getRole(),
                        userDetails.getPermissions()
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
                new UserInfoDTO(
                        userDetails.getUserId(),
                        userDetails.getUsername(),
                        userDetails.getClinicId(),
                        userDetails.getRole(),
                        userDetails.getPermissions()
                )
        ));
    }

    @PostMapping("/logout")
    @Operation(summary = "User logout")
    public ResponseEntity<Void> logout(@Valid @RequestBody RefreshTokenDTO dto) {
        refreshTokenService.revoke(dto.refreshToken());
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/me")
    @Operation(summary = "Get current user info")
    public ResponseEntity<UserInfoDTO> me(Authentication authentication) {
        CustomUserDetails userDetails = (CustomUserDetails) authentication.getPrincipal();
        return ResponseEntity.ok(new UserInfoDTO(
                userDetails.getUserId(),
                userDetails.getUsername(),
                userDetails.getClinicId(),
                userDetails.getRole(),
                userDetails.getPermissions()
        ));
    }
}