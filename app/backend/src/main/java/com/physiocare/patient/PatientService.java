package com.physiocare.patient;

import com.physiocare.exception.BusinessRuleViolationException;
import com.physiocare.exception.EntityNotFoundException;
import jakarta.persistence.LockModeType;
import jakarta.persistence.OptimisticLockException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.Period;
import java.time.Year;
import java.util.List;
import java.util.Optional;

@Service
@Transactional
public class PatientService {

    private final PatientRepository patientRepository;
    private final PatientUidSequenceRepository uidSequenceRepository;

    public PatientService(PatientRepository patientRepository, PatientUidSequenceRepository uidSequenceRepository) {
        this.patientRepository = patientRepository;
        this.uidSequenceRepository = uidSequenceRepository;
    }

    public PatientDTO create(PatientCreateDTO dto) {
        // Check for duplicate phone
        if (patientRepository.existsByPhoneAndClinicId(dto.phone(), dto.clinicId())) {
            throw new BusinessRuleViolationException("PHONE_ALREADY_EXISTS",
                    "Patient with phone number " + dto.phone() + " already exists");
        }

        // Check for duplicate email if provided
        if (dto.email() != null && !dto.email().isBlank() &&
                patientRepository.existsByEmailAndClinicId(dto.email(), dto.clinicId())) {
            throw new BusinessRuleViolationException("EMAIL_ALREADY_EXISTS",
                    "Patient with email " + dto.email() + " already exists");
        }

        // Calculate age from date of birth
        int age = Period.between(dto.dateOfBirth(), LocalDate.now()).getYears();

        String patientUid = generatePatientUid(dto.clinicId());

        Patient patient = new Patient();
        patient.setPatientUid(patientUid);
        patient.setFirstName(dto.firstName());
        patient.setLastName(dto.lastName());
        patient.setGender(dto.gender());
        patient.setDateOfBirth(dto.dateOfBirth());
        patient.setAge(age);
        patient.setBloodGroup(dto.bloodGroup());
        patient.setPhone(dto.phone());
        patient.setEmail(dto.email());
        patient.setAddress(dto.address());
        patient.setLatitude(dto.latitude());
        patient.setLongitude(dto.longitude());
        patient.setEmergencyContactName(dto.emergencyContactName());
        patient.setEmergencyContactPhone(dto.emergencyContactPhone());
        patient.setEmergencyContactRelation(dto.emergencyContactRelation());
        patient.setMedicalHistory(dto.medicalHistory());
        patient.setSurgicalHistory(dto.surgicalHistory());
        patient.setAllergies(dto.allergies());
        patient.setStatus(PatientStatus.ACTIVE);
        patient.setClinicId(dto.clinicId());

        Patient saved = patientRepository.save(patient);
        return toDTO(saved);
    }

    @Transactional(readOnly = true)
    public PatientDTO findById(Long id) {
        Patient patient = patientRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Patient not found with id: " + id));
        return toDTO(patient);
    }

    @Transactional(readOnly = true)
    public PatientDTO findByPatientUid(String patientUid) {
        Patient patient = patientRepository.findByPatientUid(patientUid)
                .orElseThrow(() -> new EntityNotFoundException("Patient not found with UID: " + patientUid));
        return toDTO(patient);
    }

    @Transactional(readOnly = true)
    public Page<PatientListItemDTO> findAll(PatientFilterDTO filter, Pageable pageable) {
        return patientRepository.findByClinicIdWithFilters(
                filter.clinicId(),
                filter.status(),
                filter.search(),
                pageable
        ).map(this::toListItemDTO);
    }

    public PatientDTO update(Long id, PatientUpdateDTO dto) {
        Patient patient = patientRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Patient not found with id: " + id));

        // Check phone uniqueness if changed
        if (dto.phone() != null && !dto.phone().equals(patient.getPhone())) {
            if (patientRepository.existsByPhoneAndClinicId(dto.phone(), patient.getClinicId())) {
                throw new BusinessRuleViolationException("PHONE_ALREADY_EXISTS",
                        "Patient with phone number " + dto.phone() + " already exists");
            }
            patient.setPhone(dto.phone());
        }

        // Check email uniqueness if changed
        if (dto.email() != null && !dto.email().equals(patient.getEmail())) {
            if (!dto.email().isBlank() && patientRepository.existsByEmailAndClinicId(dto.email(), patient.getClinicId())) {
                throw new BusinessRuleViolationException("EMAIL_ALREADY_EXISTS",
                        "Patient with email " + dto.email() + " already exists");
            }
            patient.setEmail(dto.email());
        }

        // Update fields if provided
        if (dto.firstName() != null) patient.setFirstName(dto.firstName());
        if (dto.lastName() != null) patient.setLastName(dto.lastName());
        if (dto.gender() != null) patient.setGender(dto.gender());
        if (dto.dateOfBirth() != null) {
            patient.setDateOfBirth(dto.dateOfBirth());
            patient.setAge(Period.between(dto.dateOfBirth(), LocalDate.now()).getYears());
        }
        if (dto.bloodGroup() != null) patient.setBloodGroup(dto.bloodGroup());
        if (dto.address() != null) patient.setAddress(dto.address());
        if (dto.latitude() != null) patient.setLatitude(dto.latitude());
        if (dto.longitude() != null) patient.setLongitude(dto.longitude());
        if (dto.emergencyContactName() != null) patient.setEmergencyContactName(dto.emergencyContactName());
        if (dto.emergencyContactPhone() != null) patient.setEmergencyContactPhone(dto.emergencyContactPhone());
        if (dto.emergencyContactRelation() != null) patient.setEmergencyContactRelation(dto.emergencyContactRelation());
        if (dto.medicalHistory() != null) patient.setMedicalHistory(dto.medicalHistory());
        if (dto.surgicalHistory() != null) patient.setSurgicalHistory(dto.surgicalHistory());
        if (dto.allergies() != null) patient.setAllergies(dto.allergies());
        if (dto.status() != null) patient.setStatus(dto.status());

        Patient saved = patientRepository.save(patient);
        return toDTO(saved);
    }

    public void delete(Long id) {
        Patient patient = patientRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Patient not found with id: " + id));
        patientRepository.delete(patient);
    }

    @Transactional(readOnly = true)
    public long countByClinicId(Long clinicId) {
        return patientRepository.countByClinicId(clinicId);
    }

    @Transactional(readOnly = true)
    public long countByStatusAndClinicId(PatientStatus status, Long clinicId) {
        return patientRepository.countByStatusAndClinicId(status, clinicId);
    }

    /**
     * Generates a unique patient UID in format PHY-YYYY-NNNN
     * Uses a dedicated sequence table with atomic upsert to ensure concurrency safety.
     * The sequence resets each year.
     */
    @Transactional
    public String generatePatientUid(Long clinicId) {
        int currentYear = Year.now().getValue();
        String prefix = "PHY-" + currentYear + "-";

        Long nextSequence = uidSequenceRepository.getNextSequenceValue(currentYear, clinicId);

        return String.format("%s%04d", prefix, nextSequence);
    }

    private PatientDTO toDTO(Patient patient) {
        return new PatientDTO(
                patient.getId(),
                patient.getPatientUid(),
                patient.getFirstName(),
                patient.getLastName(),
                patient.getGender(),
                patient.getDateOfBirth(),
                patient.getAge(),
                patient.getBloodGroup(),
                patient.getPhone(),
                patient.getEmail(),
                patient.getAddress(),
                patient.getLatitude(),
                patient.getLongitude(),
                patient.getEmergencyContactName(),
                patient.getEmergencyContactPhone(),
                patient.getEmergencyContactRelation(),
                patient.getMedicalHistory(),
                patient.getSurgicalHistory(),
                patient.getAllergies(),
                patient.getStatus(),
                patient.getClinicId(),
                patient.getCreatedAt(),
                patient.getUpdatedAt()
        );
    }

    private PatientListItemDTO toListItemDTO(Patient patient) {
        return new PatientListItemDTO(
                patient.getId(),
                patient.getPatientUid(),
                patient.getFullName(),
                patient.getGender(),
                patient.getAge(),
                patient.getPhone(),
                patient.getStatus(),
                patient.getCreatedAt()
        );
    }
}