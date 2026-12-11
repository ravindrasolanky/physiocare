package com.physiocare.auth;

import com.physiocare.security.JwtTokenProvider;
import com.physiocare.user.User;
import com.physiocare.user.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Base64;

@Service
@Transactional
public class RefreshTokenService {

    private final RefreshTokenRepository refreshTokenRepository;
    private final JwtTokenProvider jwtTokenProvider;
    private final UserRepository userRepository;
    private final SecureRandom secureRandom = new SecureRandom();

    public RefreshTokenService(RefreshTokenRepository refreshTokenRepository,
                               JwtTokenProvider jwtTokenProvider,
                               UserRepository userRepository) {
        this.refreshTokenRepository = refreshTokenRepository;
        this.jwtTokenProvider = jwtTokenProvider;
        this.userRepository = userRepository;
    }

    public String createRefreshToken(Long userId) {
        String token = generateSecureToken();
        LocalDateTime expiryDate = LocalDateTime.now()
                .plus(Duration.ofMillis(jwtTokenProvider.getRefreshTokenExpiryMs()));

        RefreshToken refreshToken = new RefreshToken();
        refreshToken.setToken(token);

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("User not found: " + userId));
        refreshToken.setUser(user);

        refreshToken.setExpiryDate(expiryDate);
        refreshToken.setRevoked(false);

        refreshTokenRepository.save(refreshToken);
        return token;
    }

    public RefreshToken verifyAndRotate(String token) {
        RefreshToken refreshToken = refreshTokenRepository.findByToken(token)
                .orElseThrow(() -> new IllegalArgumentException("Invalid refresh token"));

        if (!refreshToken.isValid()) {
            throw new IllegalArgumentException("Refresh token expired or revoked");
        }

        // Revoke the old token
        refreshToken.setRevoked(true);
        refreshTokenRepository.save(refreshToken);

        // Create new token for the same user
        String newToken = createRefreshToken(refreshToken.getUser().getId());

        // Return the old token entity (revoked) for reference
        return refreshToken;
    }

    public void revoke(String token) {
        refreshTokenRepository.revokeByToken(token);
    }

    public void revokeAllForUser(Long userId) {
        refreshTokenRepository.revokeAllByUserId(userId);
    }

    public void cleanupExpired() {
        refreshTokenRepository.deleteExpired(LocalDateTime.now());
    }

    private String generateSecureToken() {
        byte[] randomBytes = new byte[64];
        secureRandom.nextBytes(randomBytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(randomBytes);
    }
}