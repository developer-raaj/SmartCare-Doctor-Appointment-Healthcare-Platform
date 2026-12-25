package com.smartcare.service;

import com.smartcare.dto.AppointmentRequest;
import com.smartcare.dto.AppointmentResponse;
import com.smartcare.entity.Appointment;
import com.smartcare.entity.Doctor;
import com.smartcare.entity.DoctorSlot;
import com.smartcare.entity.Patient;
import com.smartcare.enums.AppointmentStatus;
import com.smartcare.enums.DoctorApprovalStatus;
import com.smartcare.enums.SlotStatus;
import com.smartcare.repository.AppointmentRepository;
import com.smartcare.repository.DoctorRepository;
import com.smartcare.repository.DoctorSlotRepository;
import com.smartcare.repository.PatientRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AppointmentService {

    private final AppointmentRepository appointmentRepository;
    private final PatientRepository patientRepository;
    private final DoctorRepository doctorRepository;
    private final DoctorSlotRepository doctorSlotRepository;

    @Transactional
    public AppointmentResponse bookAppointment(AppointmentRequest request) {

        // 1. Validate patient
        Patient patient = patientRepository.findById(request.getPatientId())
                .orElseThrow(() ->
                        new RuntimeException("Patient not found"));

        // 2. Validate doctor
        Doctor doctor = doctorRepository.findById(request.getDoctorId())
                .orElseThrow(() ->
                        new RuntimeException("Doctor not found"));

        // 3. Check doctor approval
        if (doctor.getApprovalStatus() != DoctorApprovalStatus.APPROVED) {
            throw new RuntimeException("Doctor is not approved");
        }

        // 4. Validate doctor slot
        DoctorSlot slot = doctorSlotRepository.findById(request.getDoctorSlotId())
                .orElseThrow(() ->
                        new RuntimeException("Doctor slot not found"));

        // 5. Check slot belongs to selected doctor
        if (!slot.getDoctor().getId().equals(doctor.getId())) {
            throw new RuntimeException(
                    "Selected slot does not belong to this doctor");
        }

        // 6. Check slot availability
        if (slot.getStatus() != SlotStatus.AVAILABLE) {
            throw new RuntimeException("Selected slot is not available");
        }

        // 7. Prevent duplicate booking
        if (appointmentRepository.existsByDoctorSlotId(slot.getId())) {
            throw new RuntimeException("This slot is already booked");
        }

        // 8. Create appointment
        Appointment appointment = new Appointment();

        appointment.setAppointmentNumber(
                "APT-" + UUID.randomUUID().toString()
                        .substring(0, 8).toUpperCase());

        appointment.setPatient(patient);
        appointment.setDoctor(doctor);
        appointment.setDoctorSlot(slot);
        appointment.setAppointmentDate(slot.getSlotDate());
        appointment.setConsultationFee(doctor.getConsultationFee());
        appointment.setReason(request.getReason());
        appointment.setStatus(AppointmentStatus.PENDING);

        // 9. Save appointment
        Appointment savedAppointment =
                appointmentRepository.save(appointment);

        // 10. Update slot status
        slot.setStatus(SlotStatus.BOOKED);
        doctorSlotRepository.save(slot);

        // 11. Return response
        return mapToResponse(savedAppointment);
    }

    private AppointmentResponse mapToResponse(Appointment appointment) {

        AppointmentResponse response = new AppointmentResponse();

        response.setId(appointment.getId());
        response.setAppointmentNumber(
                appointment.getAppointmentNumber());

        response.setPatientId(
                appointment.getPatient().getId());
        response.setPatientName(
                appointment.getPatient().getUser().getName());

        response.setDoctorId(
                appointment.getDoctor().getId());
        response.setDoctorName(
                appointment.getDoctor().getUser().getName());

        response.setDoctorSlotId(
                appointment.getDoctorSlot().getId());

        response.setAppointmentDate(
                appointment.getAppointmentDate());

        response.setConsultationFee(
                appointment.getConsultationFee());

        response.setStatus(appointment.getStatus());
        response.setReason(appointment.getReason());
        response.setCreatedAt(appointment.getCreatedAt());

        return response;
    }
}
