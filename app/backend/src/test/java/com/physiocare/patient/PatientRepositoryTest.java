package com.physiocare.patient;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;

@DataJpaTest
@ActiveProfiles("test")
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Testcontainers
class PatientRepositoryTest {

    @Container
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16")
            .withDatabaseName("physiocare_test")
            .withUsername("test")
            .withPassword("test");

    @DynamicPropertySource
    static void configure(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
    }

    @Autowired
    private PatientRepository patientRepository;

    @Autowired
    private PatientUidSequenceRepository sequenceRepository;

    @Test
    void findByPatientUid_returnsPatient() {
        // Given
        Patient patient = createPatient("PHY-2026-0001", "John", "Doe", LocalDate.of(1990, 1, 15),
                "9876543210", "john@test.com", 1L);
        patientRepository.saveAndFlush(patient);

        // When
        Optional<Patient> result = patientRepository.findByPatientUid("PHY-2026-0001");

        // Then
        assertThat(result).isPresent();
        assertThat(result.get().getFirstName()).isEqualTo("John");
        assertThat(result.get().getLastName()).isEqualTo("Doe");
        assertThat(result.get().getPatientUid()).isEqualTo("PHY-2026-0001");
    }

    @Test
    void findByPatientUid_notFound_returnsEmpty() {
        // When
        Optional<Patient> result = patientRepository.findByPatientUid("PHY-2026-9999");

        // Then
        assertThat(result).isEmpty();
    }

    @Test
    void findByPhoneAndClinicId_returnsPatient() {
        // Given
        Patient patient = createPatient("PHY-2026-0001", "John", "Doe", LocalDate.of(1990, 1, 15),
                "9876543210", "john@test.com", 1L);
        patientRepository.saveAndFlush(patient);

        // When
        Optional<Patient> result = patientRepository.findByPhoneAndClinicId("9876543210", 1L);

        // Then
        assertThat(result).isPresent();
        assertThat(result.get().getPhone()).isEqualTo("9876543210");
    }

    @Test
    void findByEmailAndClinicId_returnsPatient() {
        // Given
        Patient patient = createPatient("PHY-2026-0001", "John", "Doe", LocalDate.of(1990, 1, 15),
                "9876543210", "john@test.com", 1L);
        patientRepository.saveAndFlush(patient);

        // When
        Optional<Patient> result = patientRepository.findByEmailAndClinicId("john@test.com", 1L);

        // Then
        assertThat(result).isPresent();
        assertThat(result.get().getEmail()).isEqualTo("john@test.com");
    }

    @Test
    void existsByPatientUid_returnsTrueWhenExists() {
        // Given
        Patient patient = createPatient("PHY-2026-0001", "John", "Doe", LocalDate.of(1990, 1, 15),
                "9876543210", "john@test.com", 1L);
        patientRepository.saveAndFlush(patient);

        // When
        boolean exists = patientRepository.existsByPatientUid("PHY-2026-0001");

        // Then
        assertThat(exists).isTrue();
    }

    @Test
    void existsByPatientUid_returnsFalseWhenNotExists() {
        // When
        boolean exists = patientRepository.existsByPatientUid("PHY-2026-9999");

        // Then
        assertThat(exists).isFalse();
    }

    @Test
    void existsByPhoneAndClinicId_returnsTrueWhenExists() {
        // Given
        Patient patient = createPatient("PHY-2026-0001", "John", "Doe", LocalDate.of(1990, 1, 15),
                "9876543210", "john@test.com", 1L);
        patientRepository.saveAndFlush(patient);

        // When
        boolean exists = patientRepository.existsByPhoneAndClinicId("9876543210", 1L);

        // Then
        assertThat(exists).isTrue();
    }

    @Test
    void existsByEmailAndClinicId_returnsTrueWhenExists() {
        // Given
        Patient patient = createPatient("PHY-2026-0001", "John", "Doe", LocalDate.of(1990, 1, 15),
                "9876543210", "john@test.com", 1L);
        patientRepository.saveAndFlush(patient);

        // When
        boolean exists = patientRepository.existsByEmailAndClinicId("john@test.com", 1L);

        // Then
        assertThat(exists).isTrue();
    }

    @Test
    void findByStatusAndClinicId_returnsPagedResults() {
        // Given
        Patient p1 = createPatient("PHY-2026-0001", "John", "Doe", LocalDate.of(1990, 1, 15),
                "9876543210", "john@test.com", 1L);
        p1.setStatus(PatientStatus.ACTIVE);

        Patient p2 = createPatient("PHY-2026-0002", "Jane", "Smith", LocalDate.of(1995, 5, 20),
                "9876543211", "jane@test.com", 1L);
        p2.setStatus(PatientStatus.INACTIVE);

        Patient p3 = createPatient("PHY-2026-0003", "Bob", "Wilson", LocalDate.of(1985, 10, 10),
                "9876543212", "bob@test.com", 1L);
        p3.setStatus(PatientStatus.ACTIVE);

        patientRepository.saveAllAndFlush(List.of(p1, p2, p3));

        // When
        Pageable pageable = PageRequest.of(0, 10);
        Page<Patient> result = patientRepository.findByStatusAndClinicId(PatientStatus.ACTIVE, 1L, pageable);

        // Then
        assertThat(result.getContent()).extracting(Patient::getPatientUid)
                .containsExactlyInAnyOrder("PHY-2026-0001", "PHY-2026-0003");
        assertThat(result.getTotalElements()).isEqualTo(2);
    }

    @Test
    void findByClinicId_returnsAllPatientsForClinic() {
        // Given
        Patient p1 = createPatient("PHY-2026-0001", "John", "Doe", LocalDate.of(1990, 1, 15),
                "9876543210", "john@test.com", 1L);
        Patient p2 = createPatient("PHY-2026-0002", "Jane", "Smith", LocalDate.of(1995, 5, 20),
                "9876543211", "jane@test.com", 1L);
        Patient p3 = createPatient("PHY-2026-0003", "Bob", "Wilson", LocalDate.of(1985, 10, 10),
                "9876543212", "bob@test.com", 2L); // Different clinic

        patientRepository.saveAllAndFlush(List.of(p1, p2, p3));

        // When
        Pageable pageable = PageRequest.of(0, 10);
        Page<Patient> result = patientRepository.findByClinicId(1L, pageable);

        // Then
        assertThat(result.getContent()).hasSize(2);
        assertThat(result.getTotalElements()).isEqualTo(2);
    }

    @Test
    void findByClinicIdWithFilters_returnsFilteredResults() {
        // Given
        Patient p1 = createPatient("PHY-2026-0001", "John", "Doe", LocalDate.of(1990, 1, 15),
                "9876543210", "john@test.com", 1L);
        p1.setStatus(PatientStatus.ACTIVE);

        Patient p2 = createPatient("PHY-2026-0002", "Jane", "Smith", LocalDate.of(1995, 5, 20),
                "9876543211", "jane@test.com", 1L);
        p2.setStatus(PatientStatus.INACTIVE);

        Patient p3 = createPatient("PHY-2026-0003", "Bob", "Wilson", LocalDate.of(1985, 10, 10),
                "9876543212", "bob@test.com", 1L);
        p3.setStatus(PatientStatus.ACTIVE);

        patientRepository.saveAllAndFlush(List.of(p1, p2, p3));

        // When: Filter by status ACTIVE
        Pageable pageable = PageRequest.of(0, 10);
        Page<Patient> result = patientRepository.findByClinicIdWithFilters(1L, PatientStatus.ACTIVE, null, pageable);

        // Then
        assertThat(result.getContent()).hasSize(2);
        assertThat(result.getContent().get(0).getPatientUid()).isEqualTo("PHY-2026-0003");
        assertThat(result.getContent().get(1).getPatientUid()).isEqualTo("PHY-2026-0001");

        // When: Search by name "Jane"
        Page<Patient> searchResult = patientRepository.findByClinicIdWithFilters(1L, null, "Jane", pageable);

        // Then
        assertThat(searchResult.getContent()).hasSize(1);
        assertThat(searchResult.getContent().get(0).getFirstName()).isEqualTo("Jane");

        // When: Search by phone
        Page<Patient> phoneSearch = patientRepository.findByClinicIdWithFilters(1L, null, "9876543212", pageable);

        // Then
        assertThat(phoneSearch.getContent()).hasSize(1);
        assertThat(phoneSearch.getContent().get(0).getPatientUid()).isEqualTo("PHY-2026-0003");

        // When: Search by email
        Page<Patient> emailSearch = patientRepository.findByClinicIdWithFilters(1L, null, "john@test.com", pageable);

        // Then
        assertThat(emailSearch.getContent()).hasSize(1);
        assertThat(emailSearch.getContent().get(0).getPatientUid()).isEqualTo("PHY-2026-0001");

        // When: Search by patient UID
        Page<Patient> uidSearch = patientRepository.findByClinicIdWithFilters(1L, null, "PHY-2026-0002", pageable);

        // Then
        assertThat(uidSearch.getContent()).hasSize(1);
        assertThat(uidSearch.getContent().get(0).getPatientUid()).isEqualTo("PHY-2026-0002");
    }

    @Test
    void countByClinicId_returnsCorrectCount() {
        // Given
        Patient p1 = createPatient("PHY-2026-0001", "John", "Doe", LocalDate.of(1990, 1, 15),
                "9876543210", "john@test.com", 1L);
        Patient p2 = createPatient("PHY-2026-0002", "Jane", "Smith", LocalDate.of(1995, 5, 20),
                "9876543211", "jane@test.com", 1L);
        Patient p3 = createPatient("PHY-2026-0003", "Bob", "Wilson", LocalDate.of(1985, 10, 10),
                "9876543212", "bob@test.com", 2L);

        patientRepository.saveAllAndFlush(List.of(p1, p2, p3));

        // When
        long count = patientRepository.countByClinicId(1L);

        // Then
        assertThat(count).isEqualTo(2);
    }

    @Test
    void countByStatusAndClinicId_returnsCorrectCount() {
        // Given
        Patient p1 = createPatient("PHY-2026-0001", "John", "Doe", LocalDate.of(1990, 1, 15),
                "9876543210", "john@test.com", 1L);
        p1.setStatus(PatientStatus.ACTIVE);

        Patient p2 = createPatient("PHY-2026-0002", "Jane", "Smith", LocalDate.of(1995, 5, 20),
                "9876543211", "jane@test.com", 1L);
        p2.setStatus(PatientStatus.INACTIVE);

        Patient p3 = createPatient("PHY-2026-0003", "Bob", "Wilson", LocalDate.of(1985, 10, 10),
                "9876543212", "bob@test.com", 1L);
        p3.setStatus(PatientStatus.ACTIVE);

        patientRepository.saveAllAndFlush(List.of(p1, p2, p3));

        // When
        long activeCount = patientRepository.countByStatusAndClinicId(PatientStatus.ACTIVE, 1L);
        long inactiveCount = patientRepository.countByStatusAndClinicId(PatientStatus.INACTIVE, 1L);

        // Then
        assertThat(activeCount).isEqualTo(2);
        assertThat(inactiveCount).isEqualTo(1);
    }

    @Test
    void patientUidSequence_getNextSequenceValue_returnsSequentialValues() {
        // Given
        int year = 2026;
        Long clinicId = 1L;

        // When: First call
        Long seq1 = sequenceRepository.getNextSequenceValue(year, clinicId);

        // When: Second call
        Long seq2 = sequenceRepository.getNextSequenceValue(year, clinicId);

        // When: Third call
        Long seq3 = sequenceRepository.getNextSequenceValue(year, clinicId);

        // Then
        assertThat(seq1).isEqualTo(1L);
        assertThat(seq2).isEqualTo(2L);
        assertThat(seq3).isEqualTo(3L);
    }

    @Test
    void patientUidSequence_getNextSequenceValue_resetsForNewYear() {
        // Given
        Long clinicId = 1L;

        // When: Generate sequences for year 2026
        Long seq1_2026 = sequenceRepository.getNextSequenceValue(2026, clinicId);
        Long seq2_2026 = sequenceRepository.getNextSequenceValue(2026, clinicId);

        // When: Generate sequences for year 2027 (should reset to 1)
        Long seq1_2027 = sequenceRepository.getNextSequenceValue(2027, clinicId);
        Long seq2_2027 = sequenceRepository.getNextSequenceValue(2027, clinicId);

        // Then
        assertThat(seq1_2026).isEqualTo(1L);
        assertThat(seq2_2026).isEqualTo(2L);
        assertThat(seq1_2027).isEqualTo(1L);
        assertThat(seq2_2027).isEqualTo(2L);
    }

    @Test
    void patientUidSequence_getNextSequenceValue_separateByClinic() {
        // Given
        int year = 2026;

        // When: Generate sequences for clinic 1
        Long seq1_c1 = sequenceRepository.getNextSequenceValue(year, 1L);
        Long seq2_c1 = sequenceRepository.getNextSequenceValue(year, 1L);

        // When: Generate sequences for clinic 2
        Long seq1_c2 = sequenceRepository.getNextSequenceValue(year, 2L);
        Long seq2_c2 = sequenceRepository.getNextSequenceValue(year, 2L);

        // Then
        assertThat(seq1_c1).isEqualTo(1L);
        assertThat(seq2_c1).isEqualTo(2L);
        assertThat(seq1_c2).isEqualTo(1L);
        assertThat(seq2_c2).isEqualTo(2L);
    }

    @Test
    void save_andFlush_persistsPatientWithAllFields() {
        // Given
        Patient patient = createPatient("PHY-2026-0001", "John", "Doe", LocalDate.of(1990, 1, 15),
                "9876543210", "john@test.com", 1L);
        patient.setBloodGroup("O+");
        patient.setAddress("123 Main St");
        patient.setLatitude(new BigDecimal("12.34567890"));
        patient.setLongitude(new BigDecimal("98.76543210"));
        patient.setEmergencyContactName("Jane Doe");
        patient.setEmergencyContactPhone("9876543211");
        patient.setEmergencyContactRelation("Spouse");
        patient.setMedicalHistory("Diabetes");
        patient.setSurgicalHistory("Appendectomy");
        patient.setAllergies("Penicillin");
        patient.setStatus(PatientStatus.ACTIVE);

        // When
        Patient saved = patientRepository.saveAndFlush(patient);

        // Then
        assertThat(saved.getId()).isNotNull();
        assertThat(saved.getPatientUid()).isEqualTo("PHY-2026-0001");
        assertThat(saved.getBloodGroup()).isEqualTo("O+");
        assertThat(saved.getAddress()).isEqualTo("123 Main St");
        assertThat(saved.getLatitude()).isEqualTo(new BigDecimal("12.34567890"));
        assertThat(saved.getLongitude()).isEqualTo(new BigDecimal("98.76543210"));
        assertThat(saved.getEmergencyContactName()).isEqualTo("Jane Doe");
        assertThat(saved.getEmergencyContactPhone()).isEqualTo("9876543211");
        assertThat(saved.getEmergencyContactRelation()).isEqualTo("Spouse");
        assertThat(saved.getMedicalHistory()).isEqualTo("Diabetes");
        assertThat(saved.getSurgicalHistory()).isEqualTo("Appendectomy");
        assertThat(saved.getAllergies()).isEqualTo("Penicillin");
        assertThat(saved.getStatus()).isEqualTo(PatientStatus.ACTIVE);
        assertThat(saved.getCreatedAt()).isNotNull();
        assertThat(saved.getUpdatedAt()).isNotNull();
        assertThat(saved.getVersion()).isEqualTo(0L);
    }

    @Test
    void update_incrementsVersion() {
        // Given
        Patient patient = createPatient("PHY-2026-0001", "John", "Doe", LocalDate.of(1990, 1, 15),
                "9876543210", "john@test.com", 1L);
        Patient saved = patientRepository.saveAndFlush(patient);
        Long initialVersion = saved.getVersion();

        // When
        saved.setFirstName("Jane");
        Patient updated = patientRepository.saveAndFlush(saved);

        // Then
        assertThat(updated.getVersion()).isEqualTo(initialVersion + 1);
        assertThat(updated.getFirstName()).isEqualTo("Jane");
    }

    private Patient createPatient(String patientUid, String firstName, String lastName,
                                  LocalDate dob, String phone, String email, Long clinicId) {
        Patient patient = new Patient();
        patient.setPatientUid(patientUid);
        patient.setFirstName(firstName);
        patient.setLastName(lastName);
        patient.setGender(Gender.MALE);
        patient.setDateOfBirth(dob);
        patient.setAge(36);
        patient.setPhone(phone);
        patient.setEmail(email);
        patient.setClinicId(clinicId);
        patient.setStatus(PatientStatus.ACTIVE);
        return patient;
    }
}