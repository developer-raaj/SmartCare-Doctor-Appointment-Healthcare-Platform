package com.smartcare.controller;

import com.smartcare.entity.Patient;
import com.smartcare.service.PatientService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import com.smartcare.dto.PatientProfileResponse;
import org.springframework.security.core.Authentication;

import java.util.List;

@Tag(
        name = "Patients",
        description = "APIs for patient registration and management"
)
@RestController
@RequestMapping("/api/patients")
public class PatientController {

    private final PatientService patientService;

    public PatientController(PatientService patientService) {
        this.patientService = patientService;
    }

    // Get All Patients
    @Operation(
            summary = "Get All Patients",
            description = "Retrieve all registered patients. Admin access required."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Patients retrieved successfully"),
            @ApiResponse(responseCode = "403", description = "Access denied")
    })
    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping
    public List<Patient> getAllPatients() {
        return patientService.getAllPatients();
    }

    // Get Patient By ID
    @Operation(
            summary = "Get Patient By ID",
            description = "Retrieve patient details using patient ID. Patient or Admin access required."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Patient retrieved successfully"),
            @ApiResponse(responseCode = "403", description = "Access denied"),
            @ApiResponse(responseCode = "404", description = "Patient not found")
    })
    @PreAuthorize("hasRole('ADMIN') or " +
            "(hasRole('PATIENT') and " +
            "@appointmentSecurity.isPatientOwner(#id))")
    @GetMapping("/{id}")
    public Patient getPatientById(@PathVariable Long id) {
        return patientService.getPatientById(id);
    }

    // Delete Patient
    @Operation(
            summary = "Delete Patient",
            description = "Delete a patient using patient ID. Admin access required."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Patient deleted successfully"),
            @ApiResponse(responseCode = "403", description = "Access denied"),
            @ApiResponse(responseCode = "404", description = "Patient not found")
    })
    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("/{id}")
    public String deletePatient(@PathVariable Long id) {
        patientService.deletePatient(id);
        return "Patient deleted successfully";
    }

    // Get Logged-in Patient Profile
    @Operation(
            summary = "Get My Patient Profile",
            description = "Retrieve the profile of the currently authenticated patient."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200",
                    description = "Patient profile retrieved successfully"),
            @ApiResponse(responseCode = "403",
                    description = "Access denied"),
            @ApiResponse(responseCode = "404",
                    description = "Patient profile not found")
    })
    @PreAuthorize("hasRole('PATIENT')")
    @GetMapping("/me")
    public PatientProfileResponse getMyProfile(
            Authentication authentication) {

        String email = authentication.getName();

        return patientService.getMyProfile(email);
    }

}
