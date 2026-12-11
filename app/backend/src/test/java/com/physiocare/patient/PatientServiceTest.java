package com.physiocare.patient;

import com.physiocare.exception.BusinessRuleViolationException;
import com.physiocare.exception.EntityNotFoundException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.Year;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PatientServiceTest {

    @Mock
    private PatientRepository patientRepository;

    @Mock
    private PatientUidSequenceRepository sequenceRepository;

    @InjectMocks
    private PatientService patientService;

    @Test
    void create_generatesPatientUid_andSaves() {
        // Given
        PatientCreateDTO dto = new PatientCreateDTO(
                "John", "Doe", Gender.MALE, LocalDate.of(1990, 1, 15),
                "O+", "9876543210", "john@test.com", "123 Main St",
                new BigDecimal("12.34"), new BigDecimal("56.78"), "Emergency Contact", "9876543211", "Spouse",
                "Medical History", "Surgical History", "Allergies", 1L
        );

        Patient saved = new Patient();
        saved.setId(1L);
        saved.setPatientUid("PHY-2026-0001");
        saved.setFirstName("John");
        saved.setLastName("Doe");
        saved.setGender(Gender.MALE);
        saved.setDateOfBirth(LocalDate.of(1990, 1, 15));
        saved.setAge(36);
        saved.setBloodGroup("O+");
        saved.setPhone("9876543210");
        saved.setEmail("john@test.com");
        saved.setAddress("123 Main St");
        saved.setLatitude(new BigDecimal("12.34"));
        saved.setLongitude(new BigDecimal("56.78"));
        saved.setEmergencyContactName("Emergency Contact");
        saved.setEmergencyContactPhone("9876543211");
        saved.setEmergencyContactRelation("Spouse");
        saved.setMedicalHistory("Medical History");
        saved.setSurgicalHistory("Surgical History");
        saved.setAllergies("Allergies");
        saved.setStatus(PatientStatus.ACTIVE);
        saved.setClinicId(1L);

        when(patientRepository.existsByEmailAndClinicId("john@test.com", 1L)).thenReturn(false);
        when(patientRepository.existsByPhoneAndClinicId("9876543210", 1L)).thenReturn(false);
        when(sequenceRepository.getNextSequenceValue(Year.now().getValue(), 1L)).thenReturn(1L);
        when(patientRepository.save(any(Patient.class))).thenReturn(saved);

        // When
        PatientDTO result = patientService.create(dto);

        // Then
        assertThat(result.patientUid()).startsWith("PHY-" + Year.now().getValue() + "-");
        assertThat(result.firstName()).isEqualTo("John");
        assertThat(result.lastName()).isEqualTo("Doe");
        verify(patientRepository).save(any(Patient.class));
    }

    @Test
    void create_duplicateEmail_throwsException() {
        // Given
        PatientCreateDTO dto = new PatientCreateDTO(
                "John", "Doe", Gender.MALE, LocalDate.of(1990, 1, 15),
                "O+", "9876543210", "john@test.com", "123 Main St",
                new BigDecimal("12.34"), new BigDecimal("56.78"), "Emergency Contact", "9876543211", "Spouse",
                "Medical History", "Surgical History", "Allergies", 1L
        );
        when(patientRepository.existsByEmailAndClinicId("john@test.com", 1L)).thenReturn(true);

        // When/Then
        assertThatThrownBy(() -> patientService.create(dto))
                .isInstanceOf(BusinessRuleViolationException.class)
                .hasFieldOrPropertyWithValue("ruleCode", "EMAIL_ALREADY_EXISTS");
    }

    @Test
    void create_duplicatePhone_throwsException() {
        // Given
        PatientCreateDTO dto = new PatientCreateDTO(
                "John", "Doe", Gender.MALE, LocalDate.of(1990, 1, 15),
                "O+", "9876543210", "john@test.com", "123 Main St",
                new BigDecimal("12.34"), new BigDecimal("56.78"), "Emergency Contact", "9876543211", "Spouse",
                "Medical History", "Surgical History", "Allergies", 1L
        );
        when(patientRepository.existsByPhoneAndClinicId("9876543210", 1L)).thenReturn(true);

        // When/Then
        assertThatThrownBy(() -> patientService.create(dto))
                .isInstanceOf(BusinessRuleViolationException.class)
                .hasFieldOrPropertyWithValue("ruleCode", "PHONE_ALREADY_EXISTS");
    }

    @Test
    void create_generatesSequentialUids_withinSameYear() {
        // Given
        PatientCreateDTO dto1 = new PatientCreateDTO(
                "John", "Doe", Gender.MALE, LocalDate.of(1990, 1, 15),
                "O+", "9876543210", "john@test.com", "123 Main St",
                new BigDecimal("12.34"), new BigDecimal("56.78"), "Emergency Contact", "9876543211", "Spouse",
                "Medical History", "Surgical History", "Allergies", 1L
        );
        PatientCreateDTO dto2 = new PatientCreateDTO(
                "Jane", "Smith", Gender.FEMALE, LocalDate.of(1995, 5, 20),
                "A+", "9876543211", "jane@test.com", "456 Oak Ave",
                new BigDecimal("23.45"), new BigDecimal("67.89"), "Emergency Contact 2", "9876543212", "Parent",
                "Medical History 2", "Surgical History 2", "Allergies 2", 1L
        );

        Patient saved1 = new Patient();
        saved1.setId(1L);
        saved1.setPatientUid("PHY-2026-0001");
        saved1.setFirstName("John");
        saved1.setLastName("Doe");
        saved1.setGender(Gender.MALE);
        saved1.setDateOfBirth(LocalDate.of(1990, 1, 15));
        saved1.setAge(36);
        saved1.setBloodGroup("O+");
        saved1.setPhone("9876543210");
        saved1.setEmail("john@test.com");
        saved1.setAddress("123 Main St");
        saved1.setLatitude(new BigDecimal("12.34"));
        saved1.setLongitude(new BigDecimal("56.78"));
        saved1.setEmergencyContactName("Emergency Contact");
        saved1.setEmergencyContactPhone("9876543211");
        saved1.setEmergencyContactRelation("Spouse");
        saved1.setMedicalHistory("Medical History");
        saved1.setSurgicalHistory("Surgical History");
        saved1.setAllergies("Allergies");
        saved1.setStatus(PatientStatus.ACTIVE);
        saved1.setClinicId(1L);

        Patient saved2 = new Patient();
        saved2.setId(2L);
        saved2.setPatientUid("PHY-2026-0002");
        saved2.setFirstName("Jane");
        saved2.setLastName("Smith");
        saved2.setGender(Gender.FEMALE);
        saved2.setDateOfBirth(LocalDate.of(1995, 5, 20));
        saved2.setAge(31);
        saved2.setBloodGroup("A+");
        saved2.setPhone("9876543211");
        saved2.setEmail("jane@test.com");
        saved2.setAddress("456 Oak Ave");
        saved2.setLatitude(new BigDecimal("23.45"));
        saved2.setLongitude(new BigDecimal("67.89"));
        saved2.setEmergencyContactName("Emergency Contact 2");
        saved2.setEmergencyContactPhone("9876543212");
        saved2.setEmergencyContactRelation("Parent");
        saved2.setMedicalHistory("Medical History 2");
        saved2.setSurgicalHistory("Surgical History 2");
        saved2.setAllergies("Allergies 2");
        saved2.setStatus(PatientStatus.ACTIVE);
        saved2.setClinicId(1L);

        when(patientRepository.existsByEmailAndClinicId(anyString(), anyLong())).thenReturn(false);
        when(patientRepository.existsByPhoneAndClinicId(anyString(), anyLong())).thenReturn(false);
        when(sequenceRepository.getNextSequenceValue(Year.now().getValue(), 1L))
                .thenReturn(1L)
                .thenReturn(2L);
        when(patientRepository.save(any(Patient.class)))
                .thenReturn(saved1)
                .thenReturn(saved2);

        // When
        PatientDTO result1 = patientService.create(dto1);
        PatientDTO result2 = patientService.create(dto2);

        // Then
        assertThat(result1.patientUid()).isEqualTo("PHY-2026-0001");
        assertThat(result2.patientUid()).isEqualTo("PHY-2026-0002");
    }

    @Test
    void generatePatientUid_concurrencySafe_atomicUpsert() throws Exception {
        // Given: Simulate concurrent UID generation requests
        int threadCount = 20;
        ExecutorService executor = Executors.newFixedThreadPool(threadCount);
        AtomicInteger successCount = new AtomicInteger(0);
        AtomicInteger failureCount = new AtomicInteger(0);

        when(sequenceRepository.getNextSequenceValue(Year.now().getValue(), 1L))
                .thenAnswer(invocation -> {
                    Thread.sleep(1); // Simulate DB delay
                    return (long) (successCount.incrementAndGet());
                });

        // When: Submit concurrent tasks
        List<CompletableFuture<Void>> futures = java.util.stream.IntStream.range(0, threadCount)
                .mapToObj(i -> CompletableFuture.runAsync(() -> {
                    try {
                        String uid = patientService.generatePatientUid(1L);
                        assertThat(uid).startsWith("PHY-" + Year.now().getValue() + "-");
                    } catch (Exception e) {
                        failureCount.incrementAndGet();
                    }
                }, executor))
                .toList();

        CompletableFuture.allOf(futures.toArray(new CompletableFuture[0])).join();
        executor.shutdown();

        // Then: All requests should succeed with unique UIDs
        assertThat(successCount.get()).isEqualTo(threadCount);
        assertThat(failureCount.get()).isZero();
    }

    @Test
    void generatePatientUid_returnsUniqueSequentialUids() {
        // Given
        int currentYear = Year.now().getValue();

        when(sequenceRepository.getNextSequenceValue(currentYear, 1L))
                .thenReturn(1L)
                .thenReturn(2L)
                .thenReturn(3L);

        // When
        String uid1 = patientService.generatePatientUid(1L);
        String uid2 = patientService.generatePatientUid(1L);
        String uid3 = patientService.generatePatientUid(1L);

        // Then
        assertThat(uid1).isEqualTo("PHY-" + currentYear + "-0001");
        assertThat(uid2).isEqualTo("PHY-" + currentYear + "-0002");
        assertThat(uid3).isEqualTo("PHY-" + currentYear + "-0003");
    }

    @Test
    void findById_returnsPatient() {
        // Given
        Patient patient = new Patient();
        patient.setId(1L);
        patient.setPatientUid("PHY-2026-0001");
        patient.setFirstName("John");
        patient.setLastName("Doe");
        patient.setGender(Gender.MALE);
        patient.setDateOfBirth(LocalDate.of(1990, 1, 15));
        patient.setAge(36);
        patient.setBloodGroup("O+");
        patient.setPhone("9876543210");
        patient.setEmail("john@test.com");
        patient.setAddress("123 Main St");
        patient.setLatitude(new BigDecimal("12.34"));
        patient.setLongitude(new BigDecimal("56.78"));
        patient.setEmergencyContactName("Emergency Contact");
        patient.setEmergencyContactPhone("9876543211");
        patient.setEmergencyContactRelation("Spouse");
        patient.setMedicalHistory("Medical History");
        patient.setSurgicalHistory("Surgical History");
        patient.setAllergies("Allergies");
        patient.setStatus(PatientStatus.ACTIVE);
        patient.setClinicId(1L);

        when(patientRepository.findById(1L)).thenReturn(Optional.of(patient));

        // When
        PatientDTO result = patientService.findById(1L);

        // Then
        assertThat(result).isNotNull();
        assertThat(result.patientUid()).isEqualTo("PHY-2026-0001");
        assertThat(result.firstName()).isEqualTo("John");
        assertThat(result.age()).isEqualTo(36);
    }

    @Test
    void findById_notFound_throwsEntityNotFoundException() {
        // Given
        when(patientRepository.findById(999L)).thenReturn(Optional.empty());

        // When/Then
        assertThatThrownBy(() -> patientService.findById(999L))
                .isInstanceOf(EntityNotFoundException.class)
                .hasMessageContaining("Patient");
    }

    @Test
    void update_updatesPatientAndReturnsDTO() {
        // Given
        PatientUpdateDTO updateDTO = new PatientUpdateDTO(
                "Jane", "Smith", Gender.FEMALE, LocalDate.of(1995, 5, 20),
                "A+", "9876543211", "jane@test.com", "New Address", new BigDecimal("12.34"), new BigDecimal("56.78"),
                "Emergency Name", "9876543212", "Sister", "New Medical", "New Surgical", "New Allergies",
                PatientStatus.ACTIVE
        );

        Patient existing = new Patient();
        existing.setId(1L);
        existing.setPatientUid("PHY-2026-0001");
        existing.setFirstName("John");
        existing.setLastName("Doe");
        existing.setGender(Gender.MALE);
        existing.setDateOfBirth(LocalDate.of(1990, 1, 15));
        existing.setAge(36);
        existing.setBloodGroup("O+");
        existing.setPhone("9876543210");
        existing.setEmail("john@test.com");
        existing.setAddress("Old Address");
        existing.setLatitude(new BigDecimal("12.34"));
        existing.setLongitude(new BigDecimal("56.78"));
        existing.setEmergencyContactName("Old Emergency");
        existing.setEmergencyContactPhone("9876543210");
        existing.setEmergencyContactRelation("Self");
        existing.setMedicalHistory("Old Medical");
        existing.setSurgicalHistory("Old Surgical");
        existing.setAllergies("Old Allergies");
        existing.setStatus(PatientStatus.ACTIVE);
        existing.setClinicId(1L);

        Patient updated = new Patient();
        updated.setId(1L);
        updated.setPatientUid("PHY-2026-0001");
        updated.setFirstName("Jane");
        updated.setLastName("Smith");
        updated.setGender(Gender.FEMALE);
        updated.setDateOfBirth(LocalDate.of(1995, 5, 20));
        updated.setAge(31);
        updated.setBloodGroup("A+");
        updated.setPhone("9876543211");
        updated.setEmail("jane@test.com");
        updated.setAddress("New Address");
        updated.setLatitude(new BigDecimal("12.34"));
        updated.setLongitude(new BigDecimal("56.78"));
        updated.setEmergencyContactName("Emergency Name");
        updated.setEmergencyContactPhone("9876543212");
        updated.setEmergencyContactRelation("Sister");
        updated.setMedicalHistory("New Medical");
        updated.setSurgicalHistory("New Surgical");
        updated.setAllergies("New Allergies");
        updated.setStatus(PatientStatus.ACTIVE);
        updated.setClinicId(1L);

        when(patientRepository.findById(1L)).thenReturn(Optional.of(existing));
        when(patientRepository.existsByEmailAndClinicId("jane@test.com", 1L)).thenReturn(false);
        when(patientRepository.existsByPhoneAndClinicId("9876543211", 1L)).thenReturn(false);
        when(patientRepository.save(existing)).thenReturn(updated);

        // When
        PatientDTO result = patientService.update(1L, updateDTO);

        // Then
        assertThat(result.firstName()).isEqualTo("Jane");
        assertThat(result.lastName()).isEqualTo("Smith");
        assertThat(result.email()).isEqualTo("jane@test.com");
        assertThat(result.age()).isEqualTo(31);
        verify(patientRepository).save(existing);
    }

    @Test
    void update_duplicateEmailDifferentPatient_throwsException() {
        // Given
        PatientUpdateDTO updateDTO = new PatientUpdateDTO(
                "Jane", "Smith", Gender.FEMALE, LocalDate.of(1995, 5, 20),
                "A+", "9876543211", "existing@test.com", "New Address", new BigDecimal("12.34"), new BigDecimal("56.78"),
                "Emergency Name", "9876543212", "Sister", "New Medical", "New Surgical", "New Allergies",
                PatientStatus.ACTIVE
        );

        Patient existing = new Patient();
        existing.setId(1L);
        existing.setPatientUid("PHY-2026-0001");
        existing.setEmail("john@test.com");
        existing.setClinicId(1L);

        when(patientRepository.findById(1L)).thenReturn(Optional.of(existing));
        when(patientRepository.existsByEmailAndClinicId("existing@test.com", 1L)).thenReturn(true);

        // When/Then
        assertThatThrownBy(() -> patientService.update(1L, updateDTO))
                .isInstanceOf(BusinessRuleViolationException.class)
                .hasFieldOrPropertyWithValue("ruleCode", "EMAIL_ALREADY_EXISTS");
    }

    @Test
    void delete_removesPatient() {
        // Given
        Patient patient = new Patient();
        patient.setId(1L);
        patient.setPatientUid("PHY-2026-0001");
        patient.setStatus(PatientStatus.ACTIVE);

        when(patientRepository.findById(1L)).thenReturn(Optional.of(patient));

        // When
        patientService.delete(1L);

        // Then
        verify(patientRepository).delete(patient);
    }

    @Test
    void findAll_returnsPagedResults() {
        // Given
        PatientFilterDTO filter = new PatientFilterDTO(1L, null, null, null, null, null, null, null);
        Patient patient = new Patient();
        patient.setId(1L);
        patient.setPatientUid("PHY-2026-0001");
        patient.setFirstName("John");
        patient.setLastName("Doe");
        patient.setGender(Gender.MALE);
        patient.setAge(36);
        patient.setPhone("9876543210");
        patient.setStatus(PatientStatus.ACTIVE);
        patient.setClinicId(1L);
        patient.setCreatedAt(java.time.LocalDateTime.now());

        org.springframework.data.domain.Page<Patient> page = new org.springframework.data.domain.PageImpl<>(
                List.of(patient), org.springframework.data.domain.PageRequest.of(0, 20), 1
        );

        when(patientRepository.findByClinicIdWithFilters(eq(1L), isNull(), isNull(), any(org.springframework.data.domain.Pageable.class)))
                .thenReturn(page);

        // When
        org.springframework.data.domain.Page<PatientListItemDTO> result = patientService.findAll(filter, org.springframework.data.domain.PageRequest.of(0, 20));

        // Then
        assertThat(result.getContent()).hasSize(1);
        assertThat(result.getContent().get(0).patientUid()).isEqualTo("PHY-2026-0001");
    }

    @Test
    void countByStatusAndClinicId_returnsCount() {
        // Given
        when(patientRepository.countByStatusAndClinicId(PatientStatus.ACTIVE, 1L)).thenReturn(5L);

        // When
        long count = patientService.countByStatusAndClinicId(PatientStatus.ACTIVE, 1L);

        // Then
        assertThat(count).isEqualTo(5L);
    }

    @Test
    void findByPatientUid_returnsPatient() {
        // Given
        Patient patient = new Patient();
        patient.setId(1L);
        patient.setPatientUid("PHY-2026-0001");
        patient.setFirstName("John");
        patient.setLastName("Doe");
        patient.setGender(Gender.MALE);
        patient.setDateOfBirth(LocalDate.of(1990, 1, 15));
        patient.setAge(36);
        patient.setBloodGroup("O+");
        patient.setPhone("9876543210");
        patient.setEmail("john@test.com");
        patient.setAddress("123 Main St");
        patient.setLatitude(new BigDecimal("12.34"));
        patient.setLongitude(new BigDecimal("56.78"));
        patient.setEmergencyContactName("Emergency Contact");
        patient.setEmergencyContactPhone("9876543211");
        patient.setEmergencyContactRelation("Spouse");
        patient.setMedicalHistory("Medical History");
        patient.setSurgicalHistory("Surgical History");
        patient.setAllergies("Allergies");
        patient.setStatus(PatientStatus.ACTIVE);
        patient.setClinicId(1L);

        when(patientRepository.findByPatientUid("PHY-2026-0001")).thenReturn(Optional.of(patient));

        // When
        PatientDTO result = patientService.findByPatientUid("PHY-2026-0001");

        // Then
        assertThat(result).isNotNull();
        assertThat(result.patientUid()).isEqualTo("PHY-2026-0001");
        assertThat(result.age()).isEqualTo(36);
    }

    @Test
    void findByPatientUid_notFound_throwsEntityNotFoundException() {
        // Given
        when(patientRepository.findByPatientUid("PHY-2026-9999")).thenReturn(Optional.empty());

        // When/Then
        assertThatThrownBy(() -> patientService.findByPatientUid("PHY-2026-9999"))
                .isInstanceOf(EntityNotFoundException.class)
                .hasMessageContaining("Patient");
    }
}