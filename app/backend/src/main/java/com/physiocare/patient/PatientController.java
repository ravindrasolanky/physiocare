package com.physiocare.patient;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;

@RestController
@RequestMapping("/api/v1/patients")
@Tag(name = "Patients", description = "Patient EMR management")
public class PatientController {

    private final PatientService patientService;

    public PatientController(PatientService patientService) {
        this.patientService = patientService;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('PATIENT_READ')")
    @Operation(summary = "List patients with pagination, search and filters")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Paged list of patients",
                content = @Content(schema = @Schema(implementation = PatientListItemDTO.class))),
        @ApiResponse(responseCode = "401", description = "Unauthorized"),
        @ApiResponse(responseCode = "403", description = "Forbidden - requires PATIENT_READ permission")
    })
    public ResponseEntity<Page<PatientListItemDTO>> list(
            PatientFilterDTO filter,
            @PageableDefault(size = 20) Pageable pageable) {
        return ResponseEntity.ok(patientService.findAll(filter, pageable));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('PATIENT_READ')")
    @Operation(summary = "Get patient by ID (full EMR view)")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Patient details",
                content = @Content(schema = @Schema(implementation = PatientDTO.class))),
        @ApiResponse(responseCode = "401", description = "Unauthorized"),
        @ApiResponse(responseCode = "403", description = "Forbidden"),
        @ApiResponse(responseCode = "404", description = "Patient not found")
    })
    public ResponseEntity<PatientDTO> getById(@PathVariable Long id) {
        return ResponseEntity.ok(patientService.findById(id));
    }

    @GetMapping("/uid/{patientUid}")
    @PreAuthorize("hasAuthority('PATIENT_READ')")
    @Operation(summary = "Get patient by UID")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Patient details",
                content = @Content(schema = @Schema(implementation = PatientDTO.class))),
        @ApiResponse(responseCode = "401", description = "Unauthorized"),
        @ApiResponse(responseCode = "403", description = "Forbidden"),
        @ApiResponse(responseCode = "404", description = "Patient not found")
    })
    public ResponseEntity<PatientDTO> getByPatientUid(@PathVariable String patientUid) {
        return ResponseEntity.ok(patientService.findByPatientUid(patientUid));
    }

    @PostMapping
    @PreAuthorize("hasAuthority('PATIENT_CREATE')")
    @Operation(summary = "Create new patient (auto-generates UID)")
    @ApiResponses({
        @ApiResponse(responseCode = "201", description = "Patient created",
                content = @Content(schema = @Schema(implementation = PatientDTO.class))),
        @ApiResponse(responseCode = "400", description = "Validation error"),
        @ApiResponse(responseCode = "401", description = "Unauthorized"),
        @ApiResponse(responseCode = "403", description = "Forbidden - requires PATIENT_CREATE permission"),
        @ApiResponse(responseCode = "409", description = "Phone or email already exists")
    })
    public ResponseEntity<PatientDTO> create(@Valid @RequestBody PatientCreateDTO dto) {
        PatientDTO created = patientService.create(dto);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(created.id())
                .toUri();
        return ResponseEntity.created(location).body(created);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('PATIENT_UPDATE')")
    @Operation(summary = "Update patient")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Patient updated",
                content = @Content(schema = @Schema(implementation = PatientDTO.class))),
        @ApiResponse(responseCode = "400", description = "Validation error"),
        @ApiResponse(responseCode = "401", description = "Unauthorized"),
        @ApiResponse(responseCode = "403", description = "Forbidden - requires PATIENT_UPDATE permission"),
        @ApiResponse(responseCode = "404", description = "Patient not found"),
        @ApiResponse(responseCode = "409", description = "Phone or email already exists")
    })
    public ResponseEntity<PatientDTO> update(@PathVariable Long id, @Valid @RequestBody PatientUpdateDTO dto) {
        return ResponseEntity.ok(patientService.update(id, dto));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('PATIENT_DELETE')")
    @Operation(summary = "Soft delete patient (sets status to INACTIVE)")
    @ApiResponses({
        @ApiResponse(responseCode = "204", description = "Patient deleted"),
        @ApiResponse(responseCode = "401", description = "Unauthorized"),
        @ApiResponse(responseCode = "403", description = "Forbidden - requires PATIENT_DELETE permission"),
        @ApiResponse(responseCode = "404", description = "Patient not found")
    })
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        patientService.delete(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/count")
    @PreAuthorize("hasAuthority('PATIENT_READ')")
    @Operation(summary = "Get patient count for clinic")
    public ResponseEntity<Long> count(@RequestParam Long clinicId) {
        return ResponseEntity.ok(patientService.countByClinicId(clinicId));
    }

    @GetMapping("/count/status/{status}")
    @PreAuthorize("hasAuthority('PATIENT_READ')")
    @Operation(summary = "Get patient count by status for clinic")
    public ResponseEntity<Long> countByStatus(@PathVariable PatientStatus status, @RequestParam Long clinicId) {
        return ResponseEntity.ok(patientService.countByStatusAndClinicId(status, clinicId));
    }
}