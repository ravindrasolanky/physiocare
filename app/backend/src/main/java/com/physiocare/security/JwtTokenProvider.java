package com.physiocare.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.Jws;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Component
public class JwtTokenProvider {

    private static final Logger logger = LoggerFactory.getLogger(JwtTokenProvider.class);
    private final JwtProperties jwtProperties;
    private SecretKey key;

    public JwtTokenProvider(JwtProperties jwtProperties) {
        this.jwtProperties = jwtProperties;
    }

    @PostConstruct
    public void init() {
        String secret = jwtProperties.getSecret();
        logger.debug("JWT secret loaded, length: {}", secret != null ? secret.length() : 0);
        this.key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        logger.debug("Key algorithm: {}, format: {}, encoded length: {}", key.getAlgorithm(), key.getFormat(), key.getEncoded().length);

        // Self-validation: generate and immediately validate a token to confirm the key works in Spring context
        String testUsername = "test-user";
        Map<String, Object> claims = Map.of(
                "authorities", List.of("ROLE_ADMIN"),
                "userId", 1L,
                "clinicId", 1L,
                "role", "ADMIN"
        );
        String testToken = Jwts.builder()
                .claims(claims)
                .subject(testUsername)
                .issuer(jwtProperties.getIssuer())
                .issuedAt(new Date())
                .expiration(new Date(System.currentTimeMillis() + jwtProperties.getAccessTokenExpiryMs()))
                .signWith(key)
                .compact();
        try {
            Jwts.parser()
                    .verifyWith(key)
                    .requireIssuer(jwtProperties.getIssuer())
                    .build()
                    .parseSignedClaims(testToken);
            logger.debug("Self-validation: Token generated and validated successfully in Spring context");
        } catch (Exception e) {
            logger.warn("Self-validation FAILED: Token generation/validation failed in Spring context - {}", e.getMessage());
        }
    }

    public String generateToken(UserDetails userDetails) {
        CustomUserDetails customUserDetails = (CustomUserDetails) userDetails;

        Map<String, Object> claims = Map.of(
                "authorities", userDetails.getAuthorities().stream()
                        .map(GrantedAuthority::getAuthority)
                        .collect(Collectors.toList()),
                "userId", customUserDetails.getUserId(),
                "clinicId", customUserDetails.getClinicId(),
                "role", customUserDetails.getRole()
        );

        logger.debug("Generating token with key length: {}", key.getEncoded().length);
        String token = Jwts.builder()
                .claims(claims)
                .subject(userDetails.getUsername())
                .issuer(jwtProperties.getIssuer())
                .issuedAt(new Date())
                .expiration(new Date(System.currentTimeMillis() + jwtProperties.getAccessTokenExpiryMs()))
                .signWith(key)
                .compact();
        logger.debug("Generated token: {}", token.substring(0, Math.min(50, token.length())) + "...");
        return token;
    }

    public String generateRefreshToken(UserDetails userDetails) {
        return Jwts.builder()
                .subject(userDetails.getUsername())
                .issuer(jwtProperties.getIssuer())
                .issuedAt(new Date())
                .expiration(new Date(System.currentTimeMillis() + jwtProperties.getRefreshTokenExpiryMs()))
                .signWith(key)
                .compact();
    }

    public boolean validateToken(String token) {
        try {
            logger.debug("Validating token: issuer={}, keyLen={}, keyHash={}, tokenPrefix={}...tokenSuffix={}",
                jwtProperties.getIssuer(),
                key.getEncoded().length,
                Arrays.hashCode(key.getEncoded()),
                token != null ? token.substring(0, Math.min(20, token.length())) : "null",
                token != null && token.length() > 20 ? token.substring(token.length() - 20) : "");
            Jwts.parser()
                    .verifyWith(key)
                    .requireIssuer(jwtProperties.getIssuer())
                    .build()
                    .parseSignedClaims(token);
            logger.debug("Token validation successful");
            return true;
        } catch (io.jsonwebtoken.security.SecurityException | ExpiredJwtException e) {
            logger.warn("JWT token expired or signature invalid: {} - {}", e.getClass().getSimpleName(), e.getMessage());
            return false;
        } catch (IllegalArgumentException e) {
            logger.warn("JWT token validation failed - illegal argument: {} - {}", e.getClass().getSimpleName(), e.getMessage());
            return false;
        }
    }

    public Claims getClaims(String token) {
        logger.debug("getClaims: parsing token with issuer={}, keyLen={}, keyHash={}, tokenPrefix={}...tokenSuffix={}",
            jwtProperties.getIssuer(),
            key.getEncoded().length,
            Arrays.hashCode(key.getEncoded()),
            token != null ? token.substring(0, Math.min(20, token.length())) : "null",
            token != null && token.length() > 20 ? token.substring(token.length() - 20) : "");
        return Jwts.parser()
                .verifyWith(key)
                .requireIssuer(jwtProperties.getIssuer())
                .build()
                .parseSignedClaims(token)
                .getPayload();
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

    public String getRole(String token) {
        return getClaims(token).get("role", String.class);
    }

    public long getAccessTokenExpiryMs() {
        return jwtProperties.getAccessTokenExpiryMs();
    }

    public long getRefreshTokenExpiryMs() {
        return jwtProperties.getRefreshTokenExpiryMs();
    }

    // Package-private for testing
    SecretKey getKeyForTest() {
        return this.key;
    }

    public boolean isTokenExpired(String token) {
        try {
            Date expiration = getClaims(token).getExpiration();
            return expiration.before(new Date());
        } catch (JwtException e) {
            return true;
        }
    }
}