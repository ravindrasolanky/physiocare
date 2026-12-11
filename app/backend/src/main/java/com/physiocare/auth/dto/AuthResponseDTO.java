package com.physiocare.auth.dto;

import java.util.Set;

public record AuthResponseDTO(
        String accessToken,
        String refreshToken,
        long expiresIn,
        String tokenType,
        UserInfoDTO user
) {}