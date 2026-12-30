package com.smartcare.controller;

import com.smartcare.entity.Doctor;
import com.smartcare.dto.DoctorResponse;
import com.smartcare.dto.DoctorUpdateRequest;
import com.smartcare.serviceimpl.DoctorProfileService;
import jakarta.validation.Valid;
import com.smartcare.service.DoctorService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.data.domain.Page;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;
import org.springframework.security.access.prepost.PreAuthorize;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Tag(
        name = "Doctors",
        description = "APIs for doctor registration, retrieval, deletion and approval"
)
@RestController
@RequestMapping("/api/doctors")
public class DoctorController {

    private final DoctorService doctorService;

    private final DoctorProfileService profileService;

    public DoctorController(DoctorService doctorService,
                            DoctorProfileService profileService) {
        this.doctorService = doctorService;
        this.profileService = profileService;
    }

    @Operation(
            summary = "Search Doctors",
            description = "Search approved doctors. All filters are optional."
    )
    @GetMapping("/search")
    public Page<DoctorResponse> searchDoctors(
            @RequestParam(required = false) String name,
            @RequestParam(required = false) Long specializationId,
            @RequestParam(required = false) String city,
            @RequestParam(required = false) BigDecimal maxFee,
            @RequestParam(required = false) Integer minExperience,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate availableDate,
            @RequestParam(defaultValue = "id") String sortBy,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        return profileService.search(name, specializationId, city, maxFee,
                minExperience, availableDate, sortBy, page, size);
    }

    // Logged-in doctor's own profile
    @PreAuthorize("hasRole('DOCTOR')")
    @GetMapping("/me")
    public DoctorResponse getMyProfile() {
        return profileService.getMyProfile();
    }

    // Update own profile and fees
    @PreAuthorize("hasRole('DOCTOR') and @appointmentSecurity.isDoctorOwner(#id)")
    @PutMapping("/{id}")
    public DoctorResponse updateDoctor(
            @PathVariable Long id,
            @Valid @RequestBody DoctorUpdateRequest request) {
        return profileService.update(id, request);
    }

    // Register Doctor - ADMIN only
    @Operation(
            summary = "Register Doctor",
            description = "Register a new doctor. Admin access required."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Doctor registered successfully"),
            @ApiResponse(responseCode = "403", description = "Access denied"),
            @ApiResponse(responseCode = "400", description = "Invalid doctor data")
    })
    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping
    public DoctorResponse saveDoctor(@RequestBody Doctor doctor) {
        return profileService.get(doctorService.saveDoctor(doctor).getId());
    }

    // Get All Doctors
    @Operation(
            summary = "Get All Doctors",
            description = "Retrieve all registered doctors."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Doctors retrieved successfully")
    })
    @GetMapping
    public List<DoctorResponse> getAllDoctors() {
        return profileService.getAll();
    }

    // Get Doctor By ID
    @Operation(
            summary = "Get Doctor By ID",
            description = "Retrieve doctor details using doctor ID."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Doctor retrieved successfully"),
            @ApiResponse(responseCode = "404", description = "Doctor not found")
    })
    @GetMapping("/{id}")
    public DoctorResponse getDoctorById(@PathVariable Long id) {
        return profileService.get(id);
    }

    // Delete Doctor - ADMIN only
    @Operation(
            summary = "Delete Doctor",
            description = "Delete a doctor using doctor ID. Admin access required."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Doctor deleted successfully"),
            @ApiResponse(responseCode = "403", description = "Access denied"),
            @ApiResponse(responseCode = "404", description = "Doctor not found")
    })
    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("/{id}")
    public String deleteDoctor(@PathVariable Long id) {
        doctorService.deleteDoctor(id);
        return "Doctor deleted successfully";
    }

    // Approve Doctor - ADMIN only
    @Operation(
            summary = "Approve Doctor",
            description = "Approve a registered doctor's account. Admin access required."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Doctor approved successfully"),
            @ApiResponse(responseCode = "403", description = "Access denied"),
            @ApiResponse(responseCode = "404", description = "Doctor not found")
    })
    @PreAuthorize("hasRole('ADMIN')")
    @PutMapping("/{doctorId}/approve")
    public DoctorResponse approveDoctor(@PathVariable Long doctorId) {
        doctorService.approveDoctor(doctorId);
        return profileService.get(doctorId);
    }

    // Reject Doctor - ADMIN only
    @PreAuthorize("hasRole('ADMIN')")
    @PutMapping("/{doctorId}/reject")
    public DoctorResponse rejectDoctor(@PathVariable Long doctorId) {
        doctorService.rejectDoctor(doctorId);
        return profileService.get(doctorId);
    }
}