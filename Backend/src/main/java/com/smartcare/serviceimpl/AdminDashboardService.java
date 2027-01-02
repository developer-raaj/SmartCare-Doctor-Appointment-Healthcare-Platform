package com.smartcare.serviceimpl;

import com.smartcare.dto.AdminDashboardResponse;
import com.smartcare.enums.AppointmentStatus;
import com.smartcare.enums.DoctorApprovalStatus;
import com.smartcare.repository.AppointmentRepository;
import com.smartcare.repository.DoctorRepository;
import com.smartcare.repository.PatientRepository;
import com.smartcare.repository.SpecializationRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;

@Service
@RequiredArgsConstructor
public class AdminDashboardService {

    private final DoctorRepository doctorRepository;
    private final PatientRepository patientRepository;
    private final AppointmentRepository appointmentRepository;
    private final SpecializationRepository specializationRepository;

    @Transactional(readOnly = true)
    public AdminDashboardResponse getDashboard() {
        return new AdminDashboardResponse(
                doctorRepository.count(),
                patientRepository.count(),
                doctorRepository.countByApprovalStatus(DoctorApprovalStatus.PENDING),
                doctorRepository.countByApprovalStatus(DoctorApprovalStatus.APPROVED),
                appointmentRepository.count(),
                appointmentRepository.countByAppointmentDate(LocalDate.now()),
                appointmentRepository.countByStatus(AppointmentStatus.CANCELLED),
                specializationRepository.count());
    }
}

