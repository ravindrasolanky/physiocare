package com.physiocare.patient;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface PatientRepository extends JpaRepository<Patient, Long> {

    Optional<Patient> findByPatientUid(String patientUid);

    Optional<Patient> findByPhoneAndClinicId(String phone, Long clinicId);

    Optional<Patient> findByEmailAndClinicId(String email, Long clinicId);

    boolean existsByPatientUid(String patientUid);

    boolean existsByPhoneAndClinicId(String phone, Long clinicId);

    boolean existsByEmailAndClinicId(String email, Long clinicId);

    Page<Patient> findByStatusAndClinicId(PatientStatus status, Long clinicId, Pageable pageable);

    Page<Patient> findByClinicId(Long clinicId, Pageable pageable);

    @Query("""
        SELECT p FROM Patient p
        WHERE p.clinicId = :clinicId
        AND (:status IS NULL OR p.status = :status)
        AND (:search IS NULL OR LOWER(p.firstName) LIKE LOWER(CONCAT('%', :search, '%'))
             OR LOWER(p.lastName) LIKE LOWER(CONCAT('%', :search, '%'))
             OR LOWER(p.patientUid) LIKE LOWER(CONCAT('%', :search, '%'))
             OR p.phone LIKE CONCAT('%', :search, '%')
             OR LOWER(p.email) LIKE LOWER(CONCAT('%', :search, '%')))
        ORDER BY p.createdAt DESC
    """)
    Page<Patient> findByClinicIdWithFilters(
            @Param("clinicId") Long clinicId,
            @Param("status") PatientStatus status,
            @Param("search") String search,
            Pageable pageable
    );

    long countByClinicId(Long clinicId);

    long countByStatusAndClinicId(PatientStatus status, Long clinicId);
}