package com.smartcare.controller;

import com.smartcare.dto.*;
import com.smartcare.enums.AppointmentStatus;
import com.smartcare.service.AppointmentService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/appointments")
@RequiredArgsConstructor
public class AppointmentController {

    private final AppointmentService appointmentService;

    // Book appointment
    @PreAuthorize("hasRole('PATIENT')")
    @PostMapping("/book")
    public ResponseEntity<AppointmentResponse> bookAppointment(
            @Valid @RequestBody AppointmentRequest request) {

        AppointmentResponse response =
                appointmentService.bookAppointment(request);

        return new ResponseEntity<>(
                response, HttpStatus.CREATED);
    }

    // Get appointment by ID
    @PreAuthorize("hasRole('ADMIN') or " +
            "(hasRole('PATIENT') and " +
            "@appointmentSecurity.isPatientForAppointment(#appointmentId)) or " +
            "(hasRole('DOCTOR') and " +
            "@appointmentSecurity.isDoctorForAppointment(#appointmentId))")
    @GetMapping("/{appointmentId}")
    public ResponseEntity<AppointmentResponse> getAppointmentById(
            @PathVariable Long appointmentId) {

        AppointmentResponse response =
                appointmentService.getAppointmentById(appointmentId);

        return ResponseEntity.ok(response);
    }

    // Get patient appointments by ID
    @PreAuthorize("hasRole('ADMIN') or " +
            "(hasRole('PATIENT') and " +
            "@appointmentSecurity.isPatientOwner(#patientId))")
    @GetMapping("/patient/{patientId}")
    public ResponseEntity<List<AppointmentResponse>> getPatientAppointments(
            @PathVariable Long patientId) {

        List<AppointmentResponse> appointments =
                appointmentService.getPatientAppointments(patientId);

        return ResponseEntity.ok(appointments);
    }

    // Get Doctor's Appointments by ID
    @PreAuthorize("hasRole('ADMIN') or " +
            "(hasRole('DOCTOR') and " +
            "@appointmentSecurity.isDoctorOwner(#doctorId))")
    @GetMapping("/doctor/{doctorId}")
    public ResponseEntity<List<AppointmentResponse>> getDoctorAppointments(
            @PathVariable Long doctorId) {

        List<AppointmentResponse> appointments =
                appointmentService.getDoctorAppointments(doctorId);

        return ResponseEntity.ok(appointments);
    }

    // Cancel appointment by ID
    @PreAuthorize("hasRole('ADMIN') or " +
            "(hasRole('PATIENT') and " +
            "@appointmentSecurity.isPatientForAppointment(#appointmentId)) or " +
            "(hasRole('DOCTOR') and " +
            "@appointmentSecurity.isDoctorForAppointment(#appointmentId))")
    @PutMapping("/{appointmentId}/cancel")
    public ResponseEntity<AppointmentResponse> cancelAppointment(
            @PathVariable Long appointmentId) {

        AppointmentResponse response =
                appointmentService.cancelAppointment(appointmentId);

        return ResponseEntity.ok(response);
    }

    // Confirm appointment by ID
    @PreAuthorize("hasRole('ADMIN') or " +
            "(hasRole('DOCTOR') and " +
            "@appointmentSecurity.isDoctorForAppointment(#appointmentId))")
    @PutMapping("/{appointmentId}/confirm")
    public ResponseEntity<AppointmentResponse> confirmAppointment(
            @PathVariable Long appointmentId) {

        AppointmentResponse response =
                appointmentService.confirmAppointment(appointmentId);

        return ResponseEntity.ok(response);
    }

    @PreAuthorize("hasRole('ADMIN') or " +
            "(hasRole('DOCTOR') and " +
            "@appointmentSecurity.isDoctorForAppointment(#appointmentId))")
    @PutMapping("/{appointmentId}/complete")
    public ResponseEntity<AppointmentResponse> completeAppointment(
            @PathVariable Long appointmentId) {

        AppointmentResponse response =
                appointmentService.completeAppointment(appointmentId);

        return ResponseEntity.ok(response);
    }


    // Search appointments with pagination and sorting
    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping("/search")
    public ResponseEntity<Page<AppointmentResponse>> searchAppointments(

            @RequestParam(required = false) Long patientId,

            @RequestParam(required = false) Long doctorId,

            @RequestParam(required = false)
            AppointmentStatus status,

            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate date,

            Pageable pageable) {

        Page<AppointmentResponse> appointments =
                appointmentService.searchAppointments(
                        patientId,
                        doctorId,
                        status,
                        date,
                        pageable
                );

        return ResponseEntity.ok(appointments);
    }

    // Get all appointments in pages
    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping
    public ResponseEntity<Page<AppointmentResponse>> getAllAppointments(

            @PageableDefault(
                    page = 0,
                    size = 10)
                    Pageable pageable) {

        return ResponseEntity.ok(
                appointmentService.getAllAppointments(pageable)
        );
    }

    // Get Patient Cancellation history
    @PreAuthorize("hasRole('ADMIN') or " +
            "(hasRole('PATIENT') and " +
            "@appointmentSecurity.isPatientForAppointment(#appointmentId))")
    @GetMapping("/patient/{patientId}/cancelled")
    public ResponseEntity<List<AppointmentResponse>> getPatientCancelledAppointments(
            @PathVariable Long patientId) {

        List<AppointmentResponse> appointments =
                appointmentService.getPatientCancelledAppointments(patientId);

        return ResponseEntity.ok(appointments);
    }

    // Get Doctor Cancellation history
    @PreAuthorize("hasRole('ADMIN') or " +
            "(hasRole('DOCTOR') and " +
            "@appointmentSecurity.isDoctorOwner(#doctorId))")
    @GetMapping("/doctor/{doctorId}/cancelled")
    public ResponseEntity<List<AppointmentResponse>> getDoctorCancelledAppointments(
            @PathVariable Long doctorId) {

        List<AppointmentResponse> appointments =
                appointmentService.getDoctorCancelledAppointments(doctorId);

        return ResponseEntity.ok(appointments);
    }

    // Rescheduling the appointment
    @PreAuthorize("hasRole('ADMIN') or " +
            "(hasRole('PATIENT') and " +
            "@appointmentSecurity.isPatientForAppointment(#appointmentId))")
    @PutMapping("/{appointmentId}/reschedule")
    public ResponseEntity<AppointmentResponse> rescheduleAppointment(
            @PathVariable Long appointmentId,
            @Valid @RequestBody RescheduleAppointmentRequest request) {

        AppointmentResponse response =
                appointmentService.rescheduleAppointment(appointmentId, request);

        return ResponseEntity.ok(response);
    }

    // Get today's doctor appointments
    @PreAuthorize("hasRole('ADMIN') or " +
            "(hasRole('DOCTOR') and " +
            "@appointmentSecurity.isDoctorOwner(#doctorId))")
    @GetMapping("/doctor/{doctorId}/today")
    public List<AppointmentResponse> getTodayAppointmentsByDoctor(
            @PathVariable Long doctorId) {

        return appointmentService.getTodayAppointmentsByDoctor(doctorId);
    }

    // Get upcoming doctor appointments
    @PreAuthorize("hasRole('ADMIN') or " +
            "(hasRole('DOCTOR') and " +
            "@appointmentSecurity.isDoctorOwner(#doctorId))")
    @GetMapping("/doctor/{doctorId}/upcoming")
    public List<AppointmentResponse> getUpcomingAppointmentsByDoctor(
            @PathVariable Long doctorId) {

        return appointmentService.getUpcomingAppointmentsByDoctor(doctorId);
    }

    // Get count of doctor appointments
    @PreAuthorize("hasRole('ADMIN') or " +
            "(hasRole('DOCTOR') and " +
            "@appointmentSecurity.isDoctorOwner(#doctorId))")
    @GetMapping("/doctor/{doctorId}/counts")
    public DoctorAppointmentCountResponse getDoctorAppointmentCounts(
            @PathVariable Long doctorId) {

        return appointmentService.getDoctorAppointmentCounts(doctorId);
    }

    // Get doctor dashboard
    @PreAuthorize("hasRole('ADMIN') or " +
            "(hasRole('DOCTOR') and " +
            "@appointmentSecurity.isDoctorOwner(#doctorId))")
    @GetMapping("/doctor/{doctorId}/dashboard")
    public DoctorDashboardResponse getDoctorDashboard(
            @PathVariable Long doctorId) {

        return appointmentService.getDoctorDashboard(doctorId);
    }

    // Get today's patient appointments
    @PreAuthorize("hasRole('ADMIN') or " +
            "(hasRole('PATIENT') and " +
            "@appointmentSecurity.isPatientOwner(#patientId))")
    @GetMapping("/patient/{patientId}/today")
    public List<AppointmentResponse> getTodayAppointmentsByPatient(
            @PathVariable Long patientId) {

        return appointmentService.getTodayAppointmentsByPatient(patientId);
    }

    // Get upcoming patient appointments
    @PreAuthorize("hasRole('ADMIN') or " +
            "(hasRole('PATIENT') and " +
            "@appointmentSecurity.isPatientOwner(#patientId))")
    @GetMapping("/patient/{patientId}/upcoming")
    public List<AppointmentResponse> getUpcomingAppointmentsByPatient(
            @PathVariable Long patientId) {

        return appointmentService.getUpcomingAppointmentsByPatient(patientId);
    }

    // Get count of patient appointments
    @PreAuthorize("hasRole('ADMIN') or " +
            "(hasRole('PATIENT') and " +
            "@appointmentSecurity.isPatientOwner(#patientId))")
    @GetMapping("/patient/{patientId}/counts")
    public PatientAppointmentCountResponse getPatientAppointmentCounts(
            @PathVariable Long patientId) {

        return appointmentService.getPatientAppointmentCounts(patientId);
    }

    // Get patients dashboard
    @PreAuthorize("hasRole('ADMIN') or " +
            "(hasRole('PATIENT') and " +
            "@appointmentSecurity.isPatientOwner(#patientId))")
    @GetMapping("/patient/{patientId}/dashboard")
    public PatientDashboardResponse getPatientDashboard(
            @PathVariable Long patientId) {

        return appointmentService.getPatientDashboard(patientId);
    }
}
