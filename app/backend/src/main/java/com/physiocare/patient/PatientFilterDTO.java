package com.physiocare.patient;

import java.time.LocalDate;

public record PatientFilterDTO(
        Long clinicId,
        PatientStatus status,
        String search,
        Gender gender,
        LocalDate dateOfBirthFrom,
        LocalDate dateOfBirthTo,
        LocalDate createdAtFrom,
        LocalDate createdAtTo
) {}