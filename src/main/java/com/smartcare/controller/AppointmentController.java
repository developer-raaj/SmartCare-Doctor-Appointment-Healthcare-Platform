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


    // Search appointments with pagination and sorting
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
    @GetMapping("/patient/{patientId}/cancelled")
    public ResponseEntity<List<AppointmentResponse>> getPatientCancelledAppointments(
            @PathVariable Long patientId) {

        List<AppointmentResponse> appointments =
                appointmentService.getPatientCancelledAppointments(patientId);

        return ResponseEntity.ok(appointments);
    }

    // Get Doctor Cancellation history
    @GetMapping("/doctor/{doctorId}/cancelled")
    public ResponseEntity<List<AppointmentResponse>> getDoctorCancelledAppointments(
            @PathVariable Long doctorId) {

        List<AppointmentResponse> appointments =
                appointmentService.getDoctorCancelledAppointments(doctorId);

        return ResponseEntity.ok(appointments);
    }

    // Rescheduling the appointment
    @PutMapping("/{appointmentId}/reschedule")
    public ResponseEntity<AppointmentResponse> rescheduleAppointment(
            @PathVariable Long appointmentId,
            @Valid @RequestBody RescheduleAppointmentRequest request) {

        AppointmentResponse response =
                appointmentService.rescheduleAppointment(appointmentId, request);

        return ResponseEntity.ok(response);
    }

    // Get today's doctor appointments
    @GetMapping("/doctor/{doctorId}/today")
    public List<AppointmentResponse> getTodayAppointmentsByDoctor(
            @PathVariable Long doctorId) {

        return appointmentService.getTodayAppointmentsByDoctor(doctorId);
    }

    // Get upcoming doctor appointments
    @GetMapping("/doctor/{doctorId}/upcoming")
    public List<AppointmentResponse> getUpcomingAppointmentsByDoctor(
            @PathVariable Long doctorId) {

        return appointmentService.getUpcomingAppointmentsByDoctor(doctorId);
    }

    // Get count of doctor appointments
    @GetMapping("/doctor/{doctorId}/counts")
    public DoctorAppointmentCountResponse getDoctorAppointmentCounts(
            @PathVariable Long doctorId) {

        return appointmentService.getDoctorAppointmentCounts(doctorId);
    }

    // Get doctor dashboard
    @GetMapping("/doctor/{doctorId}/dashboard")
    public DoctorDashboardResponse getDoctorDashboard(
            @PathVariable Long doctorId) {

        return appointmentService.getDoctorDashboard(doctorId);
    }

    // Get today's patient appointments
    @GetMapping("/patient/{patientId}/today")
    public List<AppointmentResponse> getTodayAppointmentsByPatient(
            @PathVariable Long patientId) {

        return appointmentService.getTodayAppointmentsByPatient(patientId);
    }

    // Get upcoming patient appointments
    @GetMapping("/patient/{patientId}/upcoming")
    public List<AppointmentResponse> getUpcomingAppointmentsByPatient(
            @PathVariable Long patientId) {

        return appointmentService.getUpcomingAppointmentsByPatient(patientId);
    }

    // Get count of patient appointments
    @GetMapping("/patient/{patientId}/counts")
    public PatientAppointmentCountResponse getPatientAppointmentCounts(
            @PathVariable Long patientId) {

        return appointmentService.getPatientAppointmentCounts(patientId);
    }

    // Get patients dashboard
    @GetMapping("/patient/{patientId}/dashboard")
    public PatientDashboardResponse getPatientDashboard(
            @PathVariable Long patientId) {

        return appointmentService.getPatientDashboard(patientId);
    }
}
