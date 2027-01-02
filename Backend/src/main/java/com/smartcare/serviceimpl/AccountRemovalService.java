package com.smartcare.serviceimpl;

import com.smartcare.entity.Appointment;
import com.smartcare.entity.Doctor;
import com.smartcare.entity.Patient;
import com.smartcare.entity.User;
import com.smartcare.enums.AppointmentStatus;
import com.smartcare.enums.DoctorApprovalStatus;
import com.smartcare.exception.BusinessException;
import com.smartcare.exception.ResourceNotFoundException;
import com.smartcare.repository.AppointmentRepository;
import com.smartcare.repository.DoctorAvailabilityRepository;
import com.smartcare.repository.DoctorRepository;
import com.smartcare.repository.DoctorSlotRepository;
import com.smartcare.repository.PatientRepository;
import com.smartcare.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

/**
 No appointment history: the account is removed completely.
 With history: records are kept and the login is disabled.
 */
@Service
@RequiredArgsConstructor
public class AccountRemovalService {

    private final UserRepository userRepository;
    private final PatientRepository patientRepository;
    private final DoctorRepository doctorRepository;
    private final AppointmentRepository appointmentRepository;
    private final DoctorSlotRepository doctorSlotRepository;
    private final DoctorAvailabilityRepository availabilityRepository;

    @Transactional
    public void removePatient(Long patientId) {
        Patient patient = patientRepository.findById(patientId)
                .orElseThrow(() -> new ResourceNotFoundException("Patient Not Found With Id: " + patientId));
        User user = patient.getUser();
        List<Appointment> history = appointmentRepository.findByPatientId(patientId);
        if (history.isEmpty()) {
            patientRepository.delete(patient);
            userRepository.delete(user);
            return;
        }
        requireNoUpcoming(history);
        user.setEnabled(false);
    }

    @Transactional
    public void removeDoctor(Long doctorId) {
        Doctor doctor = doctorRepository.findById(doctorId)
                .orElseThrow(() -> new ResourceNotFoundException("Doctor Not Found With Id: " + doctorId));
        User user = doctor.getUser();
        List<Appointment> history = appointmentRepository.findByDoctorId(doctorId);
        if (history.isEmpty()) {
            availabilityRepository.deleteWeek(doctorId);
            doctorSlotRepository.deleteAll(doctorSlotRepository.findByDoctor_Id(doctorId));
            doctorRepository.delete(doctor);
            userRepository.delete(user);
            return;
        }
        requireNoUpcoming(history);
        doctor.setApprovalStatus(DoctorApprovalStatus.REJECTED);
        user.setEnabled(false);
    }

    @Transactional
    public void removeUser(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with ID: " + userId));
        String signedIn = SecurityContextHolder.getContext().getAuthentication().getName();
        if (user.getEmail().equalsIgnoreCase(signedIn)) {
            throw new BusinessException("You cannot delete your own account");
        }
        var patient = patientRepository.findByUserEmail(user.getEmail());
        var doctor = doctorRepository.findByUserEmail(user.getEmail());
        if (patient.isPresent()) {
            removePatient(patient.get().getId());
        } else if (doctor.isPresent()) {
            removeDoctor(doctor.get().getId());
        } else {
            userRepository.delete(user);
        }
    }

    private void requireNoUpcoming(List<Appointment> history) {
        LocalDate today = LocalDate.now();
        boolean upcoming = history.stream().anyMatch(a ->
                (a.getStatus() == AppointmentStatus.PENDING || a.getStatus() == AppointmentStatus.CONFIRMED)
                        && !a.getAppointmentDate().isBefore(today));
        if (upcoming) {
            throw new BusinessException("Cancel the upcoming appointments first");
        }
    }
}
