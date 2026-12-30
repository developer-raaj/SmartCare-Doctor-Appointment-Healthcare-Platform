package com.smartcare.controller;

import com.smartcare.dto.*;
import com.smartcare.enums.AppointmentStatus;
import com.smartcare.service.AppointmentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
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

@Tag(
        name = "Appointments",
        description = "APIs for booking, managing, searching and tracking doctor appointments"
)
@RestController
@RequestMapping("/api/appointments")
@RequiredArgsConstructor
public class AppointmentController {

    private final AppointmentService appointmentService;

    // Book appointment
    @Operation(
            summary = "Book Appointment",
            description = "Book an appointment with a doctor. Patient access required."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Appointment booked successfully"),
            @ApiResponse(responseCode = "400", description = "Invalid appointment details"),
            @ApiResponse(responseCode = "403", description = "Access denied"),
            @ApiResponse(responseCode = "404", description = "Doctor or slot not found"),
            @ApiResponse(responseCode = "409", description = "Appointment slot unavailable")
    })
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
    @Operation(
            summary = "Get Appointment By ID",
            description = "Retrieve appointment details. Accessible to Admin, the owning Patient or the assigned Doctor."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Appointment retrieved successfully"),
            @ApiResponse(responseCode = "403", description = "Access denied"),
            @ApiResponse(responseCode = "404", description = "Appointment not found")
    })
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
    @Operation(
            summary = "Get Patient Appointments",
            description = "Retrieve all appointments belonging to a patient. Accessible to Admin or the owning Patient."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Patient appointments retrieved successfully"),
            @ApiResponse(responseCode = "403", description = "Access denied"),
            @ApiResponse(responseCode = "404", description = "Patient not found")
    })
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
    @Operation(
            summary = "Get Doctor Appointments",
            description = "Retrieve all appointments assigned to a doctor. Accessible to Admin or the owning Doctor."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Doctor appointments retrieved successfully"),
            @ApiResponse(responseCode = "403", description = "Access denied"),
            @ApiResponse(responseCode = "404", description = "Doctor not found")
    })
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
    @Operation(
            summary = "Cancel Appointment",
            description = "Cancel an appointment. Accessible to Admin, the owning Patient or the assigned Doctor under the current authorization rule."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Appointment cancelled successfully"),
            @ApiResponse(responseCode = "403", description = "Access denied"),
            @ApiResponse(responseCode = "404", description = "Appointment not found"),
            @ApiResponse(responseCode = "409", description = "Appointment cannot be cancelled")
    })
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
    @Operation(
            summary = "Confirm Appointment",
            description = "Confirm a pending appointment. Accessible to Admin or the assigned Doctor."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Appointment confirmed successfully"),
            @ApiResponse(responseCode = "403", description = "Access denied"),
            @ApiResponse(responseCode = "404", description = "Appointment not found"),
            @ApiResponse(responseCode = "409", description = "Appointment cannot be confirmed")
    })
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

    // Reject appointment
    @Operation(
            summary = "Reject Appointment",
            description = "Reject a pending appointment. Accessible to Admin or the assigned Doctor."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Appointment rejected successfully"),
            @ApiResponse(responseCode = "403", description = "Access denied"),
            @ApiResponse(responseCode = "404", description = "Appointment not found"),
            @ApiResponse(responseCode = "409", description = "Appointment cannot be rejected")
    })
    @PreAuthorize("hasRole('ADMIN') or " +
            "(hasRole('DOCTOR') and " +
            "@appointmentSecurity.isDoctorForAppointment(#appointmentId))")
    @PutMapping("/{appointmentId}/reject")
    public ResponseEntity<AppointmentResponse> rejectAppointment(
            @PathVariable Long appointmentId) {

        AppointmentResponse response =
                appointmentService.rejectAppointment(appointmentId);

        return ResponseEntity.ok(response);
    }

    // Complete appointment
    @Operation(
            summary = "Complete Appointment",
            description = "Mark an appointment as completed. Accessible to Admin or the assigned Doctor."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Appointment completed successfully"),
            @ApiResponse(responseCode = "403", description = "Access denied"),
            @ApiResponse(responseCode = "404", description = "Appointment not found"),
            @ApiResponse(responseCode = "409", description = "Appointment cannot be completed")
    })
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
    @Operation(
            summary = "Search Appointments",
            description = "Search appointments using optional patient ID, doctor ID, status and date filters with pagination and sorting. Admin access required."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Search results retrieved successfully"),
            @ApiResponse(responseCode = "400", description = "Invalid search parameters"),
            @ApiResponse(responseCode = "403", description = "Access denied")
    })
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
    @Operation(
            summary = "Get All Appointments",
            description = "Retrieve all appointments with pagination and sorting. Admin access required."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Appointments retrieved successfully"),
            @ApiResponse(responseCode = "403", description = "Access denied")
    })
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
    @Operation(
            summary = "Get Patient Cancelled Appointments",
            description = "Retrieve cancelled appointments belonging to a patient. Accessible to Admin or the owning Patient."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Cancelled appointments retrieved successfully"),
            @ApiResponse(responseCode = "403", description = "Access denied"),
            @ApiResponse(responseCode = "404", description = "Patient not found")
    })
    @PreAuthorize("hasRole('ADMIN') or " +
            "(hasRole('PATIENT') and " +
            "@appointmentSecurity.isPatientOwner(#patientId))")
    @GetMapping("/patient/{patientId}/cancelled")
    public ResponseEntity<List<AppointmentResponse>> getPatientCancelledAppointments(
            @PathVariable Long patientId) {

        List<AppointmentResponse> appointments =
                appointmentService.getPatientCancelledAppointments(patientId);

        return ResponseEntity.ok(appointments);
    }

    // Get Doctor Cancellation history
    @Operation(
            summary = "Get Doctor Cancelled Appointments",
            description = "Retrieve cancelled appointments belonging to a doctor. Accessible to Admin or the owning Doctor."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Cancelled appointments retrieved successfully"),
            @ApiResponse(responseCode = "403", description = "Access denied"),
            @ApiResponse(responseCode = "404", description = "Doctor not found")
    })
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
    @Operation(
            summary = "Reschedule Appointment",
            description = "Reschedule an existing appointment. Accessible to Admin or the owning Patient."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Appointment rescheduled successfully"),
            @ApiResponse(responseCode = "400", description = "Invalid rescheduling details"),
            @ApiResponse(responseCode = "403", description = "Access denied"),
            @ApiResponse(responseCode = "404", description = "Appointment or slot not found"),
            @ApiResponse(responseCode = "409", description = "New slot unavailable")
    })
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
    @Operation(
            summary = "Get Today's Doctor Appointments",
            description = "Retrieve today's appointments for a doctor. Accessible to Admin or the owning Doctor."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Today's appointments retrieved successfully"),
            @ApiResponse(responseCode = "403", description = "Access denied"),
            @ApiResponse(responseCode = "404", description = "Doctor not found")
    })
    @PreAuthorize("hasRole('ADMIN') or " +
            "(hasRole('DOCTOR') and " +
            "@appointmentSecurity.isDoctorOwner(#doctorId))")
    @GetMapping("/doctor/{doctorId}/today")
    public List<AppointmentResponse> getTodayAppointmentsByDoctor(
            @PathVariable Long doctorId) {

        return appointmentService.getTodayAppointmentsByDoctor(doctorId);
    }

    // Get upcoming doctor appointments
    @Operation(
            summary = "Get Upcoming Doctor Appointments",
            description = "Retrieve upcoming appointments for a doctor. Accessible to Admin or the owning Doctor."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Upcoming appointments retrieved successfully"),
            @ApiResponse(responseCode = "403", description = "Access denied"),
            @ApiResponse(responseCode = "404", description = "Doctor not found")
    })
    @PreAuthorize("hasRole('ADMIN') or " +
            "(hasRole('DOCTOR') and " +
            "@appointmentSecurity.isDoctorOwner(#doctorId))")
    @GetMapping("/doctor/{doctorId}/upcoming")
    public List<AppointmentResponse> getUpcomingAppointmentsByDoctor(
            @PathVariable Long doctorId) {

        return appointmentService.getUpcomingAppointmentsByDoctor(doctorId);
    }

    // Get count of doctor appointments
    @Operation(
            summary = "Get Doctor Appointment Counts",
            description = "Retrieve appointment statistics for a doctor. Accessible to Admin or the owning Doctor."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Doctor appointment counts retrieved successfully"),
            @ApiResponse(responseCode = "403", description = "Access denied"),
            @ApiResponse(responseCode = "404", description = "Doctor not found")
    })
    @PreAuthorize("hasRole('ADMIN') or " +
            "(hasRole('DOCTOR') and " +
            "@appointmentSecurity.isDoctorOwner(#doctorId))")
    @GetMapping("/doctor/{doctorId}/counts")
    public DoctorAppointmentCountResponse getDoctorAppointmentCounts(
            @PathVariable Long doctorId) {

        return appointmentService.getDoctorAppointmentCounts(doctorId);
    }

    // Get doctor dashboard
    @Operation(
            summary = "Get Doctor Dashboard",
            description = "Retrieve appointment dashboard statistics for a doctor. Accessible to Admin or the owning Doctor."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Doctor dashboard retrieved successfully"),
            @ApiResponse(responseCode = "403", description = "Access denied"),
            @ApiResponse(responseCode = "404", description = "Doctor not found")
    })
    @PreAuthorize("hasRole('ADMIN') or " +
            "(hasRole('DOCTOR') and " +
            "@appointmentSecurity.isDoctorOwner(#doctorId))")
    @GetMapping("/doctor/{doctorId}/dashboard")
    public DoctorDashboardResponse getDoctorDashboard(
            @PathVariable Long doctorId) {

        return appointmentService.getDoctorDashboard(doctorId);
    }

    // Get today's patient appointments
    @Operation(
            summary = "Get Today's Patient Appointments",
            description = "Retrieve today's appointments for a patient. Accessible to Admin or the owning Patient."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Today's appointments retrieved successfully"),
            @ApiResponse(responseCode = "403", description = "Access denied"),
            @ApiResponse(responseCode = "404", description = "Patient not found")
    })
    @PreAuthorize("hasRole('ADMIN') or " +
            "(hasRole('PATIENT') and " +
            "@appointmentSecurity.isPatientOwner(#patientId))")
    @GetMapping("/patient/{patientId}/today")
    public List<AppointmentResponse> getTodayAppointmentsByPatient(
            @PathVariable Long patientId) {

        return appointmentService.getTodayAppointmentsByPatient(patientId);
    }

    // Get upcoming patient appointments
    @Operation(
            summary = "Get Upcoming Patient Appointments",
            description = "Retrieve upcoming appointments for a patient. Accessible to Admin or the owning Patient."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Upcoming appointments retrieved successfully"),
            @ApiResponse(responseCode = "403", description = "Access denied"),
            @ApiResponse(responseCode = "404", description = "Patient not found")
    })
    @PreAuthorize("hasRole('ADMIN') or " +
            "(hasRole('PATIENT') and " +
            "@appointmentSecurity.isPatientOwner(#patientId))")
    @GetMapping("/patient/{patientId}/upcoming")
    public List<AppointmentResponse> getUpcomingAppointmentsByPatient(
            @PathVariable Long patientId) {

        return appointmentService.getUpcomingAppointmentsByPatient(patientId);
    }

    // Get past patient appointments
    @Operation(
            summary = "Get Past Patient Appointments",
            description = "Appointments whose time has passed, newest first."
    )
    @PreAuthorize("hasRole('ADMIN') or " +
            "(hasRole('PATIENT') and " +
            "@appointmentSecurity.isPatientOwner(#patientId))")
    @GetMapping("/patient/{patientId}/past")
    public List<AppointmentResponse> getPastAppointmentsByPatient(
            @PathVariable Long patientId) {

        return appointmentService.getPastAppointmentsByPatient(patientId);
    }

    // Get count of patient appointments
    @Operation(
            summary = "Get Patient Appointment Counts",
            description = "Retrieve appointment statistics for a patient. Accessible to Admin or the owning Patient."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Patient appointment counts retrieved successfully"),
            @ApiResponse(responseCode = "403", description = "Access denied"),
            @ApiResponse(responseCode = "404", description = "Patient not found")
    })
    @PreAuthorize("hasRole('ADMIN') or " +
            "(hasRole('PATIENT') and " +
            "@appointmentSecurity.isPatientOwner(#patientId))")
    @GetMapping("/patient/{patientId}/counts")
    public PatientAppointmentCountResponse getPatientAppointmentCounts(
            @PathVariable Long patientId) {

        return appointmentService.getPatientAppointmentCounts(patientId);
    }

    // Get patient dashboard
    @Operation(
            summary = "Get Patient Dashboard",
            description = "Retrieve appointment dashboard statistics for a patient. Accessible to Admin or the owning Patient."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Patient dashboard retrieved successfully"),
            @ApiResponse(responseCode = "403", description = "Access denied"),
            @ApiResponse(responseCode = "404", description = "Patient not found")
    })
    @PreAuthorize("hasRole('ADMIN') or " +
            "(hasRole('PATIENT') and " +
            "@appointmentSecurity.isPatientOwner(#patientId))")
    @GetMapping("/patient/{patientId}/dashboard")
    public PatientDashboardResponse getPatientDashboard(
            @PathVariable Long patientId) {

        return appointmentService.getPatientDashboard(patientId);
    }

    // Get Patient Rejected Appointments
    @Operation(
            summary = "Get Patient Rejected Appointments",
            description = "Retrieve rejected appointments belonging to a patient. Accessible to Admin or the owning Patient."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Rejected appointments retrieved successfully"),
            @ApiResponse(responseCode = "403", description = "Access denied"),
            @ApiResponse(responseCode = "404", description = "Patient not found")
    })
    @PreAuthorize("hasRole('ADMIN') or " +
            "(hasRole('PATIENT') and " +
            "@appointmentSecurity.isPatientOwner(#patientId))")
    @GetMapping("/patient/{patientId}/rejected")
    public ResponseEntity<List<AppointmentResponse>> getPatientRejectedAppointments(
            @PathVariable Long patientId) {

        List<AppointmentResponse> appointments =
                appointmentService.getPatientRejectedAppointments(patientId);

        return ResponseEntity.ok(appointments);
    }

    // Get Doctor Rejected Appointments
    @Operation(
            summary = "Get Doctor Rejected Appointments",
            description = "Retrieve rejected appointments belonging to a doctor. Accessible to Admin or the owning Doctor."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Rejected appointments retrieved successfully"),
            @ApiResponse(responseCode = "403", description = "Access denied"),
            @ApiResponse(responseCode = "404", description = "Doctor not found")
    })
    @PreAuthorize("hasRole('ADMIN') or " +
            "(hasRole('DOCTOR') and " +
            "@appointmentSecurity.isDoctorOwner(#doctorId))")
    @GetMapping("/doctor/{doctorId}/rejected")
    public ResponseEntity<List<AppointmentResponse>> getDoctorRejectedAppointments(
            @PathVariable Long doctorId) {

        List<AppointmentResponse> appointments =
                appointmentService.getDoctorRejectedAppointments(doctorId);

        return ResponseEntity.ok(appointments);
    }
}
