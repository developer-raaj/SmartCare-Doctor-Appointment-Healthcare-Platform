package com.smartcare.controller;

import com.smartcare.dto.WeeklyAvailability;
import com.smartcare.serviceimpl.AvailabilityService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@Tag(name = "Doctor Availability", description = "Weekly schedule of a doctor")
@RestController
@RequestMapping("/api/doctors/{doctorId}/availability")
@RequiredArgsConstructor
public class AvailabilityController {

    private final AvailabilityService availabilityService;

    @GetMapping
    public WeeklyAvailability getAvailability(@PathVariable Long doctorId) {
        return availabilityService.get(doctorId);
    }

    @PreAuthorize("hasRole('DOCTOR') and @appointmentSecurity.isDoctorOwner(#doctorId)")
    @PutMapping
    public WeeklyAvailability saveAvailability(
            @PathVariable Long doctorId,
            @Valid @RequestBody WeeklyAvailability request) {
        return availabilityService.save(doctorId, request);
    }
}

