package com.physiocare.patient;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;

public record PatientCreateDTO(
        @NotBlank @Size(min = 1, max = 100) String firstName,
        @NotBlank @Size(min = 1, max = 100) String lastName,
        @NotNull Gender gender,
        @NotNull @Past LocalDate dateOfBirth,
        @Size(max = 10) String bloodGroup,
        @NotBlank @Pattern(regexp = "^[0-9]{10}$", message = "Phone must be 10 digits") String phone,
        @Email @Size(max = 255) String email,
        @Size(max = 500) String address,
        BigDecimal latitude,
        BigDecimal longitude,
        @Size(max = 100) String emergencyContactName,
        @Size(max = 20) String emergencyContactPhone,
        @Size(max = 50) String emergencyContactRelation,
        @Size(max = 2000) String medicalHistory,
        @Size(max = 2000) String surgicalHistory,
        @Size(max = 2000) String allergies,
        @NotNull Long clinicId
) {}