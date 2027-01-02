package com.smartcare.security;

import com.smartcare.repository.AppointmentRepository;
import com.smartcare.repository.DoctorRepository;
import com.smartcare.repository.PatientRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component("appointmentSecurity")
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AppointmentSecurity {

    private final PatientRepository patientRepository;
    private final DoctorRepository doctorRepository;
    private final AppointmentRepository appointmentRepository;

    // Get currently authenticated user's email
    private String getCurrentUserEmail() {

        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();

        if (authentication == null ||
                !authentication.isAuthenticated() ||
                "anonymousUser".equals(authentication.getPrincipal())) {
            return null;
        }

        return authentication.getName();
    }

    // Check whether logged-in patient owns the patient ID
    public boolean isPatientOwner(Long patientId) {

        String email = getCurrentUserEmail();

        if (email == null) {
            return false;
        }

        return patientRepository.findByUserEmail(email)
                .map(patient -> patient.getId().equals(patientId))
                .orElse(false);
    }

    // Check whether logged-in doctor owns the doctor ID
    public boolean isDoctorOwner(Long doctorId) {

        String email = getCurrentUserEmail();

        if (email == null) {
            return false;
        }

        return doctorRepository.findByUserEmail(email)
                .map(doctor -> doctor.getId().equals(doctorId))
                .orElse(false);
    }

    // Check whether logged-in patient owns an appointment
    public boolean isPatientForAppointment(Long appointmentId) {

        String email = getCurrentUserEmail();

        if (email == null) {
            return false;
        }

        return appointmentRepository.findById(appointmentId)
                .map(appointment ->
                        appointment.getPatient()
                                .getUser()
                                .getEmail()
                                .equals(email))
                .orElse(false);
    }

    // Check whether logged-in doctor owns an appointment
    public boolean isDoctorForAppointment(Long appointmentId) {

        String email = getCurrentUserEmail();

        if (email == null) {
            return false;
        }

        return appointmentRepository.findById(appointmentId)
                .map(appointment ->
                        appointment.getDoctor()
                                .getUser()
                                .getEmail()
                                .equals(email))
                .orElse(false);
    }
}
