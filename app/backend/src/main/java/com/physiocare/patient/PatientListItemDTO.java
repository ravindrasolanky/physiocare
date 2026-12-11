package com.physiocare.patient;

import java.time.LocalDateTime;

public record PatientListItemDTO(
        Long id,
        String patientUid,
        String fullName,
        Gender gender,
        int age,
        String phone,
        PatientStatus status,
        LocalDateTime createdAt
) {}