package com.smartcare.service;

import com.smartcare.dto.*;
import com.smartcare.enums.AppointmentStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.time.LocalDate;
import java.util.List;

public interface AppointmentService {

    AppointmentResponse bookAppointment(AppointmentRequest request);

    AppointmentResponse getAppointmentById(Long appointmentId);

    List<AppointmentResponse> getPatientAppointments(Long patientId);

    List<AppointmentResponse> getDoctorAppointments(Long doctorId);

    AppointmentResponse cancelAppointment(Long appointmentId);

    AppointmentResponse confirmAppointment(Long appointmentId);

    AppointmentResponse completeAppointment(Long appointmentId);

    Page<AppointmentResponse> searchAppointments(
            Long patientId,
            Long doctorId,
            AppointmentStatus status,
            LocalDate date,
            Pageable pageable
    );

    Page<AppointmentResponse> getAllAppointments(Pageable pageable);

    List<AppointmentResponse> getPatientCancelledAppointments(Long patientId);

    List<AppointmentResponse> getDoctorCancelledAppointments(Long doctorId);

    AppointmentResponse rescheduleAppointment(
            Long appointmentId,
            RescheduleAppointmentRequest request
    );

    List<AppointmentResponse> getTodayAppointmentsByDoctor(Long doctorId);

    List<AppointmentResponse> getUpcomingAppointmentsByDoctor(Long doctorId);

    DoctorAppointmentCountResponse getDoctorAppointmentCounts(Long doctorId);

    DoctorDashboardResponse getDoctorDashboard(Long doctorId);

    List<AppointmentResponse> getTodayAppointmentsByPatient(Long patientId);

    List<AppointmentResponse> getUpcomingAppointmentsByPatient(Long patientId);

    PatientAppointmentCountResponse getPatientAppointmentCounts(Long patientId);

    PatientDashboardResponse getPatientDashboard(Long patientId);

    AppointmentResponse rejectAppointment(Long appointmentId);

    List<AppointmentResponse> getPatientRejectedAppointments(Long patientId);

    List<AppointmentResponse> getDoctorRejectedAppointments(Long doctorId);

    List<AppointmentResponse> getPastAppointmentsByPatient(Long patientId);
}
