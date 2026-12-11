package com.physiocare.patient;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
public interface PatientUidSequenceRepository extends JpaRepository<PatientUidSequence, Long> {

    Optional<PatientUidSequence> findByYearAndClinicId(int year, Long clinicId);

    @Modifying
    @Transactional
    @Query(value = """
        INSERT INTO patient_uid_sequences (year, clinic_id, sequence_value, created_at, updated_at)
        VALUES (:year, :clinicId, 1, NOW(), NOW())
        ON CONFLICT (year, clinic_id) DO UPDATE SET
            sequence_value = patient_uid_sequences.sequence_value + 1,
            updated_at = NOW()
        RETURNING sequence_value
        """, nativeQuery = true)
    Long getNextSequenceValue(@Param("year") int year, @Param("clinicId") Long clinicId);
}