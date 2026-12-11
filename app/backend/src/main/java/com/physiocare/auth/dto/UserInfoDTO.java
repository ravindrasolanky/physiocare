package com.physiocare.auth.dto;

import java.util.Set;

public record UserInfoDTO(
        Long userId,
        String username,
        Long clinicId,
        String role,
        Set<String> permissions
) {}