package com.smartcare.controller;

import com.smartcare.dto.DoctorSlotRequest;
import com.smartcare.dto.DoctorSlotResponse;
import com.smartcare.service.DoctorSlotService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@Tag(
        name = "Doctor Slots",
        description = "APIs for managing doctor availability and appointment slots"
)
@RestController
@RequestMapping("/api/doctors")
@RequiredArgsConstructor
public class DoctorSlotController {

    private final DoctorSlotService doctorSlotService;

    // Create doctor availability slot - DOCTOR only
    @Operation(
            summary = "Create Doctor Slot",
            description = "Create an availability slot for a doctor. Doctor access required."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Doctor slot created successfully"),
            @ApiResponse(responseCode = "400", description = "Invalid slot details"),
            @ApiResponse(responseCode = "403", description = "Access denied"),
            @ApiResponse(responseCode = "404", description = "Doctor not found"),
            @ApiResponse(responseCode = "409", description = "Slot conflict")
    })
    @PreAuthorize("hasRole('DOCTOR') and " +
            "@appointmentSecurity.isDoctorOwner(#doctorId)")
    @PostMapping("/{doctorId}/slots")
    public ResponseEntity<DoctorSlotResponse> createSlot(
            @PathVariable Long doctorId,
            @RequestBody DoctorSlotRequest request) {

        DoctorSlotResponse response =
                doctorSlotService.createSlot(doctorId, request);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }

    // Get available slots for a particular date
    @Operation(
            summary = "Get Available Doctor Slots",
            description = "Retrieve available appointment slots for a doctor on a specified date."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Available slots retrieved successfully"),
            @ApiResponse(responseCode = "400", description = "Invalid date"),
            @ApiResponse(responseCode = "404", description = "Doctor not found")
    })
    @GetMapping("/{doctorId}/slots/available")
    public ResponseEntity<List<DoctorSlotResponse>> getAvailableSlots(
            @PathVariable Long doctorId,
            @RequestParam
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate date) {

        List<DoctorSlotResponse> slots =
                doctorSlotService.getAvailableSlots(doctorId, date);

        return ResponseEntity.ok(slots);
    }

    @PreAuthorize("hasRole('DOCTOR') and " +
            "@appointmentSecurity.isDoctorOwner(#doctorId)")
    @DeleteMapping("/{doctorId}/slots/{slotId}")
    public ResponseEntity<String> deleteSlot(
            @PathVariable Long doctorId,
            @PathVariable Long slotId) {
        doctorSlotService.deleteSlot(doctorId, slotId);
        return ResponseEntity.ok("Slot removed");
    }
}
