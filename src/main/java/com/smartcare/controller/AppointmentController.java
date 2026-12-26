package com.smartcare.controller;

import com.smartcare.dto.AppointmentRequest;
import com.smartcare.dto.AppointmentResponse;
import com.smartcare.enums.AppointmentStatus;
import com.smartcare.service.AppointmentService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/appointments")
@RequiredArgsConstructor
public class AppointmentController {

    private final AppointmentService appointmentService;

    // Book appointment
    @PostMapping("/book")
    public ResponseEntity<AppointmentResponse> bookAppointment(
            @Valid @RequestBody AppointmentRequest request) {

        AppointmentResponse response =
                appointmentService.bookAppointment(request);

        return new ResponseEntity<>(
                response, HttpStatus.CREATED);
    }

    // Get appointment by ID
    @GetMapping("/{appointmentId}")
    public ResponseEntity<AppointmentResponse> getAppointmentById(
            @PathVariable Long appointmentId) {

        AppointmentResponse response =
                appointmentService.getAppointmentById(appointmentId);

        return ResponseEntity.ok(response);
    }

    // Get patient appointments by ID
    @GetMapping("/patient/{patientId}")
    public ResponseEntity<List<AppointmentResponse>> getPatientAppointments(
            @PathVariable Long patientId) {

        List<AppointmentResponse> appointments =
                appointmentService.getPatientAppointments(patientId);

        return ResponseEntity.ok(appointments);
    }

    // Get Doctor's Appointments by ID
    @GetMapping("/doctor/{doctorId}")
    public ResponseEntity<List<AppointmentResponse>> getDoctorAppointments(
            @PathVariable Long doctorId) {

        List<AppointmentResponse> appointments =
                appointmentService.getDoctorAppointments(doctorId);

        return ResponseEntity.ok(appointments);
    }

    // Cancel appointment by ID
    @PutMapping("/{appointmentId}/cancel")
    public ResponseEntity<AppointmentResponse> cancelAppointment(
            @PathVariable Long appointmentId) {

        AppointmentResponse response =
                appointmentService.cancelAppointment(appointmentId);

        return ResponseEntity.ok(response);
    }

    // Confirm appointment by ID
    @PutMapping("/{appointmentId}/confirm")
    public ResponseEntity<AppointmentResponse> confirmAppointment(
            @PathVariable Long appointmentId) {

        AppointmentResponse response =
                appointmentService.confirmAppointment(appointmentId);

        return ResponseEntity.ok(response);
    }

    // Complete appointment by ID
    @PutMapping("/{appointmentId}/complete")
    public ResponseEntity<AppointmentResponse> completeAppointment(
            @PathVariable Long appointmentId) {

        AppointmentResponse response =
                appointmentService.completeAppointment(appointmentId);

        return ResponseEntity.ok(response);
    }

    // Search appointments
    @GetMapping("/search")
    public ResponseEntity<List<AppointmentResponse>> searchAppointments(

            @RequestParam(required = false) Long patientId,

            @RequestParam(required = false) Long doctorId,

            @RequestParam(required = false) AppointmentStatus status,

            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate date) {

        return ResponseEntity.ok(
                appointmentService.searchAppointments(
                        patientId,
                        doctorId,
                        status,
                        date
                )
        );
    }

    // Get all appointments
    @GetMapping
    public ResponseEntity<List<AppointmentResponse>> getAllAppointments() {

        return ResponseEntity.ok(
                appointmentService.getAllAppointments()
        );
    }
}
