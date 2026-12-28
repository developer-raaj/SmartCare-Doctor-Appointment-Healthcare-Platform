package com.smartcare.controller;

import com.smartcare.dto.DoctorSlotRequest;
import com.smartcare.dto.DoctorSlotResponse;
import com.smartcare.service.DoctorSlotService;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/doctors")
@RequiredArgsConstructor
public class DoctorSlotController {

    private final DoctorSlotService doctorSlotService;

    // Create doctor availability slot - DOCTOR only
    @PreAuthorize("hasRole('DOCTOR')")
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
}
