package com.physiocare.patient;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

public record PatientDTO(
        Long id,
        String patientUid,
        String firstName,
        String lastName,
        Gender gender,
        LocalDate dateOfBirth,
        int age,
        String bloodGroup,
        String phone,
        String email,
        String address,
        BigDecimal latitude,
        BigDecimal longitude,
        String emergencyContactName,
        String emergencyContactPhone,
        String emergencyContactRelation,
        String medicalHistory,
        String surgicalHistory,
        String allergies,
        PatientStatus status,
        Long clinicId,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
    public String getFullName() {
        return firstName + " " + lastName;
    }
}