package com.physiocare.patient;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.physiocare.security.SecurityConfig;
import com.physiocare.security.JwtTokenProvider;
import com.physiocare.security.JwtAuthenticationEntryPoint;
import com.physiocare.security.CustomAccessDeniedHandler;
import com.physiocare.user.CustomUserDetailsService;
import com.physiocare.exception.GlobalExceptionHandler;
import com.physiocare.exception.EntityNotFoundException;
import com.physiocare.exception.BusinessRuleViolationException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(PatientController.class)
@Import({SecurityConfig.class, JwtAuthenticationEntryPoint.class, CustomAccessDeniedHandler.class, com.physiocare.config.JacksonConfig.class, GlobalExceptionHandler.class})
class PatientControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private PatientService patientService;

    @MockitoBean
    private JwtTokenProvider jwtTokenProvider;

    @MockitoBean
    private CustomUserDetailsService customUserDetailsService;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    @WithMockUser(authorities = "PATIENT_READ")
    void list_returnsPagedPatients() throws Exception {
        // Given
        PatientListItemDTO dto = new PatientListItemDTO(
                1L, "PHY-2026-0001", "John Doe", Gender.MALE, 36, "9876543210",
                PatientStatus.ACTIVE, LocalDateTime.now().minusDays(5)
        );
        Page<PatientListItemDTO> page = new PageImpl<>(List.of(dto), PageRequest.of(0, 20), 1);
        when(patientService.findAll(any(PatientFilterDTO.class), any(PageRequest.class))).thenReturn(page);

        // When/Then
        mockMvc.perform(get("/api/v1/patients")
                        .param("page", "0")
                        .param("size", "20"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].patientUid").value("PHY-2026-0001"))
                .andExpect(jsonPath("$.content[0].fullName").value("John Doe"))
                .andExpect(jsonPath("$.content[0].gender").value("MALE"))
                .andExpect(jsonPath("$.content[0].age").value(36))
                .andExpect(jsonPath("$.content[0].status").value("ACTIVE"))
                .andExpect(jsonPath("$.totalElements").value(1));
    }

    @Test
    @WithMockUser(authorities = "PATIENT_READ")
    void list_withFilters_appliesFilters() throws Exception {
        // Given
        PatientFilterDTO filter = new PatientFilterDTO(
                1L, PatientStatus.ACTIVE, "John", Gender.MALE,
                null, null, null, null
        );
        PatientListItemDTO dto = new PatientListItemDTO(
                1L, "PHY-2026-0001", "John Doe", Gender.MALE, 36, "9876543210",
                PatientStatus.ACTIVE, LocalDateTime.now().minusDays(5)
        );
        Page<PatientListItemDTO> page = new PageImpl<>(List.of(dto), PageRequest.of(0, 20), 1);
        when(patientService.findAll(any(PatientFilterDTO.class), any(PageRequest.class))).thenReturn(page);

        // When/Then
        mockMvc.perform(get("/api/v1/patients")
                        .param("search", "John")
                        .param("status", "ACTIVE")
                        .param("gender", "MALE")
                        .param("clinicId", "1")
                        .param("page", "0")
                        .param("size", "20"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].patientUid").value("PHY-2026-0001"));

        verify(patientService).findAll(argThat(f ->
                f.clinicId() == 1L &&
                f.search().equals("John") &&
                f.status() == PatientStatus.ACTIVE &&
                f.gender() == Gender.MALE
        ), any(PageRequest.class));
    }

    @Test
    @WithMockUser(authorities = "PATIENT_READ")
    void getById_returnsPatient() throws Exception {
        // Given
        PatientDTO dto = new PatientDTO(
                1L, "PHY-2026-0001", "John", "Doe", Gender.MALE, LocalDate.of(1990, 1, 15), 36,
                "O+", "9876543210", "john@test.com", "123 Main St", new BigDecimal("12.34"), new BigDecimal("56.78"),
                "Jane Doe", "9876543211", "Wife", "Medical history", "Surgical history", "Allergies",
                PatientStatus.ACTIVE, 1L, LocalDateTime.now(), LocalDateTime.now()
        );
        when(patientService.findById(1L)).thenReturn(dto);

        // When/Then
        mockMvc.perform(get("/api/v1/patients/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.patientUid").value("PHY-2026-0001"))
                .andExpect(jsonPath("$.firstName").value("John"))
                .andExpect(jsonPath("$.lastName").value("Doe"))
                .andExpect(jsonPath("$.email").value("john@test.com"))
                .andExpect(jsonPath("$.status").value("ACTIVE"));
    }

    @Test
    @WithMockUser(authorities = "PATIENT_READ")
    void getById_notFound_returnsNotFound() throws Exception {
        // Given
        when(patientService.findById(999L)).thenThrow(new EntityNotFoundException("Patient not found with id: 999"));

        // When/Then
        mockMvc.perform(get("/api/v1/patients/999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.type").value("https://physiocare.com/problems/entity-not-found"))
                .andExpect(jsonPath("$.title").value("Entity Not Found"))
                .andExpect(jsonPath("$.detail").value("Patient not found with id: 999"));
    }

    @Test
    @WithMockUser(authorities = "PATIENT_READ")
    void getByPatientUid_returnsPatient() throws Exception {
        // Given
        PatientDTO dto = new PatientDTO(
                1L, "PHY-2026-0001", "John", "Doe", Gender.MALE, LocalDate.of(1990, 1, 15), 36,
                "O+", "9876543210", "john@test.com", "123 Main St", new BigDecimal("12.34"), new BigDecimal("56.78"),
                "Jane Doe", "9876543211", "Wife", "Medical history", "Surgical history", "Allergies",
                PatientStatus.ACTIVE, 1L, LocalDateTime.now(), LocalDateTime.now()
        );
        when(patientService.findByPatientUid("PHY-2026-0001")).thenReturn(dto);

        // When/Then
        mockMvc.perform(get("/api/v1/patients/uid/PHY-2026-0001"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.patientUid").value("PHY-2026-0001"));
    }

    @Test
    @WithMockUser(authorities = "PATIENT_CREATE")
    void create_validRequest_returnsCreated() throws Exception {
        // Given
        PatientCreateDTO createDTO = new PatientCreateDTO(
                "Jane", "Smith", Gender.FEMALE, LocalDate.of(1995, 5, 20),
                "A+", "9876543211", "jane@test.com", "456 Oak Ave", new BigDecimal("12.34"), new BigDecimal("56.78"),
                "Emergency Contact", "9876543212", "Sister", "Medical", "Surgical", "Allergies", 1L
        );
        PatientDTO responseDTO = new PatientDTO(
                2L, "PHY-2026-0002", "Jane", "Smith", Gender.FEMALE, LocalDate.of(1995, 5, 20), 31,
                "A+", "9876543211", "jane@test.com", "456 Oak Ave", new BigDecimal("12.34"), new BigDecimal("56.78"),
                "Emergency Contact", "9876543212", "Sister", "Medical", "Surgical", "Allergies",
                PatientStatus.ACTIVE, 1L, LocalDateTime.now(), LocalDateTime.now()
        );
        when(patientService.create(any())).thenReturn(responseDTO);

        // When/Then
        mockMvc.perform(post("/api/v1/patients")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(createDTO)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.patientUid").value("PHY-2026-0002"))
                .andExpect(jsonPath("$.firstName").value("Jane"))
                .andExpect(jsonPath("$.lastName").value("Smith"))
                .andExpect(header().exists("Location"));
    }

    @Test
    @WithMockUser(authorities = "PATIENT_CREATE")
    void create_invalidEmail_returnsBadRequest() throws Exception {
        // Given
        PatientCreateDTO createDTO = new PatientCreateDTO(
                "Jane", "Smith", Gender.FEMALE, LocalDate.of(1995, 5, 20),
                "A+", "9876543211", "invalid-email", "456 Oak Ave", new BigDecimal("12.34"), new BigDecimal("56.78"),
                "Emergency Contact", "9876543212", "Sister", "Medical", "Surgical", "Allergies", 1L
        );

        // When/Then
        mockMvc.perform(post("/api/v1/patients")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(createDTO)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.type").value("https://physiocare.com/problems/validation-error"))
                .andExpect(jsonPath("$.errors.email").exists());
    }

    @Test
    @WithMockUser(authorities = "PATIENT_CREATE")
    void create_missingFirstName_returnsBadRequest() throws Exception {
        // Given
        PatientCreateDTO createDTO = new PatientCreateDTO(
                null, "Smith", Gender.FEMALE, LocalDate.of(1995, 5, 20),
                "A+", "9876543211", "jane@test.com", "456 Oak Ave", new BigDecimal("12.34"), new BigDecimal("56.78"),
                "Emergency Contact", "9876543212", "Sister", "Medical", "Surgical", "Allergies", 1L
        );

        // When/Then
        mockMvc.perform(post("/api/v1/patients")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(createDTO)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.firstName").exists());
    }

    @Test
    @WithMockUser(authorities = "PATIENT_CREATE")
    void create_duplicateEmail_returnsConflict() throws Exception {
        // Given
        PatientCreateDTO createDTO = new PatientCreateDTO(
                "Jane", "Smith", Gender.FEMALE, LocalDate.of(1995, 5, 20),
                "A+", "9876543211", "jane@test.com", "456 Oak Ave", new BigDecimal("12.34"), new BigDecimal("56.78"),
                "Emergency Contact", "9876543212", "Sister", "Medical", "Surgical", "Allergies", 1L
        );
        when(patientService.create(any())).thenThrow(new BusinessRuleViolationException("EMAIL_ALREADY_EXISTS", "Email already exists"));

        // When/Then
        mockMvc.perform(post("/api/v1/patients")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(createDTO)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.type").value("https://physiocare.com/problems/business-rule-violation"))
                .andExpect(jsonPath("$.title").value("Business Rule Violation"))
                .andExpect(jsonPath("$.extensions.ruleCode").value("EMAIL_ALREADY_EXISTS"));
    }

    @Test
    @WithMockUser(authorities = "PATIENT_UPDATE")
    void update_validRequest_returnsOk() throws Exception {
        // Given
        PatientUpdateDTO updateDTO = new PatientUpdateDTO(
                "Jane", "Smith", Gender.FEMALE, LocalDate.of(1995, 5, 20),
                "A+", "9876543211", "jane@test.com", "Updated Address", new BigDecimal("12.34"), new BigDecimal("56.78"),
                "Emergency Contact", "9876543212", "Sister", "Updated Medical", "Updated Surgical", "Updated Allergies",
                PatientStatus.ACTIVE
        );
        PatientDTO responseDTO = new PatientDTO(
                1L, "PHY-2026-0001", "Jane", "Smith", Gender.FEMALE, LocalDate.of(1995, 5, 20), 31,
                "A+", "9876543211", "jane@test.com", "Updated Address", new BigDecimal("12.34"), new BigDecimal("56.78"),
                "Emergency Contact", "9876543212", "Sister", "Updated Medical", "Updated Surgical", "Updated Allergies",
                PatientStatus.ACTIVE, 1L, LocalDateTime.now(), LocalDateTime.now()
        );
        when(patientService.update(eq(1L), any())).thenReturn(responseDTO);

        // When/Then
        mockMvc.perform(put("/api/v1/patients/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updateDTO)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.firstName").value("Jane"))
                .andExpect(jsonPath("$.lastName").value("Smith"))
                .andExpect(jsonPath("$.address").value("Updated Address"));
    }

    @Test
    @WithMockUser(authorities = "PATIENT_UPDATE")
    void update_notFound_returnsNotFound() throws Exception {
        // Given
        PatientUpdateDTO updateDTO = new PatientUpdateDTO(
                "Jane", "Smith", Gender.FEMALE, LocalDate.of(1995, 5, 20),
                "A+", "9876543211", "jane@test.com", "Updated Address", new BigDecimal("12.34"), new BigDecimal("56.78"),
                "Emergency Contact", "9876543212", "Sister", "Updated Medical", "Updated Surgical", "Updated Allergies",
                PatientStatus.ACTIVE
        );
        when(patientService.update(eq(999L), any())).thenThrow(new EntityNotFoundException("Patient not found with id: 999"));

        // When/Then
        mockMvc.perform(put("/api/v1/patients/999")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updateDTO)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.type").value("https://physiocare.com/problems/entity-not-found"));
    }

    @Test
    @WithMockUser(authorities = "PATIENT_DELETE")
    void delete_returnsNoContent() throws Exception {
        // When/Then
        mockMvc.perform(delete("/api/v1/patients/1"))
                .andExpect(status().isNoContent());

        verify(patientService).delete(1L);
    }

    @Test
    @WithMockUser(authorities = "PATIENT_DELETE")
    void delete_notFound_returnsNotFound() throws Exception {
        // Given
        doThrow(new EntityNotFoundException("Patient not found with id: 999")).when(patientService).delete(999L);

        // When/Then
        mockMvc.perform(delete("/api/v1/patients/999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.type").value("https://physiocare.com/problems/entity-not-found"));
    }

    @Test
    @WithMockUser(authorities = "PATIENT_READ")
    void countByStatus_returnsCount() throws Exception {
        // Given
        when(patientService.countByStatusAndClinicId(PatientStatus.ACTIVE, 1L)).thenReturn(5L);

        // When/Then - returns Long directly
        mockMvc.perform(get("/api/v1/patients/count/status/ACTIVE")
                        .param("clinicId", "1"))
                .andExpect(status().isOk())
                .andExpect(content().string("5"));
    }

    @Test
    void list_unauthenticated_returnsUnauthorized() throws Exception {
        mockMvc.perform(get("/api/v1/patients"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(authorities = "WRONG_PERMISSION")
    void list_withoutPermission_returnsForbidden() throws Exception {
        mockMvc.perform(get("/api/v1/patients"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(authorities = "PATIENT_READ")
    void list_returnsCorrectPagination() throws Exception {
        // Given
        PatientListItemDTO dto1 = new PatientListItemDTO(1L, "PHY-2026-0001", "A", Gender.MALE, 30, "1", PatientStatus.ACTIVE, LocalDateTime.now());
        PatientListItemDTO dto2 = new PatientListItemDTO(2L, "PHY-2026-0002", "B", Gender.FEMALE, 25, "2", PatientStatus.ACTIVE, LocalDateTime.now());
        PatientListItemDTO dto3 = new PatientListItemDTO(3L, "PHY-2026-0003", "C", Gender.MALE, 35, "3", PatientStatus.INACTIVE, LocalDateTime.now());
        Page<PatientListItemDTO> page = new PageImpl<>(List.of(dto1, dto2), PageRequest.of(0, 2), 3);
        when(patientService.findAll(any(PatientFilterDTO.class), any(PageRequest.class))).thenReturn(page);

        // When/Then
        mockMvc.perform(get("/api/v1/patients")
                        .param("page", "0")
                        .param("size", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray())
                .andExpect(jsonPath("$.content.length()").value(2))
                .andExpect(jsonPath("$.totalElements").value(3))
                .andExpect(jsonPath("$.totalPages").value(2))
                .andExpect(jsonPath("$.number").value(0))
                .andExpect(jsonPath("$.size").value(2));
    }

    @Test
    @WithMockUser(authorities = "PATIENT_CREATE")
    void create_futureDateOfBirth_returnsBadRequest() throws Exception {
        // Given - date of birth in future
        PatientCreateDTO createDTO = new PatientCreateDTO(
                "Jane", "Smith", Gender.FEMALE, LocalDate.now().plusDays(1),
                "A+", "9876543211", "jane@test.com", "456 Oak Ave", new BigDecimal("12.34"), new BigDecimal("56.78"),
                "Emergency Contact", "9876543212", "Sister", "Medical", "Surgical", "Allergies", 1L
        );

        // When/Then
        mockMvc.perform(post("/api/v1/patients")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(createDTO)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.dateOfBirth").exists());
    }

    @Test
    @WithMockUser(authorities = "PATIENT_CREATE")
    void create_invalidPhone_returnsBadRequest() throws Exception {
        // Given
        PatientCreateDTO createDTO = new PatientCreateDTO(
                "Jane", "Smith", Gender.FEMALE, LocalDate.of(1995, 5, 20),
                "A+", "invalid-phone", "jane@test.com", "456 Oak Ave", new BigDecimal("12.34"), new BigDecimal("56.78"),
                "Emergency Contact", "9876543212", "Sister", "Medical", "Surgical", "Allergies", 1L
        );

        // When/Then
        mockMvc.perform(post("/api/v1/patients")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(createDTO)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.phone").exists());
    }
}