package com.smartcare.controller;

import com.smartcare.dto.SpecializationRequest;
import com.smartcare.entity.Specialization;
import com.smartcare.service.SpecializationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(
        name = "Specializations",
        description = "APIs for managing medical specializations"
)
@RestController
@RequestMapping("/api/specializations")
public class SpecializationController {

    private final SpecializationService specializationService;

    public SpecializationController(
            SpecializationService specializationService) {
        this.specializationService = specializationService;
    }

    // Save Specialization
    @Operation(
            summary = "Create Specialization",
            description = "Add a new medical specialization."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Specialization created successfully"),
            @ApiResponse(responseCode = "400", description = "Invalid specialization data"),
            @ApiResponse(responseCode = "409", description = "Specialization already exists")
    })
    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping
    public Specialization saveSpecialization(
            @Valid @RequestBody SpecializationRequest request) {

        return specializationService.saveSpecialization(request);
    }

    // Update Specialization
    @Operation(
            summary = "Update Specialization",
            description = "Update a medical specialization. Admin access required."
    )
    @PreAuthorize("hasRole('ADMIN')")
    @PutMapping("/{id}")
    public Specialization updateSpecialization(
            @PathVariable Long id,
            @Valid @RequestBody SpecializationRequest request) {

        return specializationService.updateSpecialization(id, request);
    }

    // Get All Specializations
    @Operation(
            summary = "Get All Specializations",
            description = "Retrieve all available medical specializations."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Specializations retrieved successfully")
    })
    @GetMapping
    public List<Specialization> getAllSpecializations() {

        return specializationService.getAllSpecializations();
    }

    // Get Specialization By ID
    @Operation(
            summary = "Get Specialization By ID",
            description = "Retrieve a medical specialization using its ID."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Specialization retrieved successfully"),
            @ApiResponse(responseCode = "404", description = "Specialization not found")
    })
    @GetMapping("/{id}")
    public Specialization getSpecializationById(
            @PathVariable Long id) {

        return specializationService.getSpecializationById(id);
    }

    // Delete Specialization
    @Operation(
            summary = "Delete Specialization",
            description = "Delete a medical specialization using its ID."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Specialization deleted successfully"),
            @ApiResponse(responseCode = "404", description = "Specialization not found")
    })
    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("/{id}")
    public String deleteSpecialization(@PathVariable Long id) {

        specializationService.deleteSpecialization(id);

        return "Specialization deleted successfully";
    }
}
