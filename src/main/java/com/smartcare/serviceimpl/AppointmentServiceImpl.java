package com.smartcare.serviceimpl;

import com.smartcare.dto.*;
import com.smartcare.entity.Appointment;
import com.smartcare.entity.Doctor;
import com.smartcare.entity.DoctorSlot;
import com.smartcare.entity.Patient;
import com.smartcare.enums.AppointmentStatus;
import com.smartcare.enums.DoctorApprovalStatus;
import com.smartcare.enums.SlotStatus;
import com.smartcare.exception.BusinessException;
import com.smartcare.exception.ResourceNotFoundException;
import com.smartcare.repository.AppointmentRepository;
import com.smartcare.repository.DoctorRepository;
import com.smartcare.repository.DoctorSlotRepository;
import com.smartcare.repository.PatientRepository;
import com.smartcare.service.AppointmentService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AppointmentServiceImpl implements AppointmentService {

    private final AppointmentRepository appointmentRepository;
    private final PatientRepository patientRepository;
    private final DoctorRepository doctorRepository;
    private final DoctorSlotRepository doctorSlotRepository;

    @Override
    @Transactional
    public AppointmentResponse bookAppointment(AppointmentRequest request) {

        // 1. Validate patient
        Patient patient = patientRepository.findById(request.getPatientId())
                .orElseThrow(() ->
                        new ResourceNotFoundException("Patient not found"));

        // 2. Validate doctor
        Doctor doctor = doctorRepository.findById(request.getDoctorId())
                .orElseThrow(() ->
                        new ResourceNotFoundException("Doctor not found"));

        // 3. Check doctor approval
        if (doctor.getApprovalStatus() != DoctorApprovalStatus.APPROVED) {
            throw new BusinessException("Doctor is not approved");
        }

        // 4. Validate doctor slot
        DoctorSlot slot = doctorSlotRepository.findByIdForUpdate(request.getDoctorSlotId())
                .orElseThrow(() ->
                        new ResourceNotFoundException("Doctor slot not found"));

        // 5. Prevent booking for past dates
        if (slot.getSlotDate().isBefore(LocalDate.now())) {
            throw new BusinessException(
                    "Cannot book appointment for a past date"
            );
        }

        // 6.Prevent booking pastime slots
        if (slot.getSlotDate().isEqual(LocalDate.now())
                && !slot.getStartTime().isAfter(LocalTime.now())) {

            throw new BusinessException(
                    "Cannot book an appointment for a past time slot"
            );
        }

        // 7. Check slot belongs to selected doctor
        if (!slot.getDoctor().getId().equals(doctor.getId())) {
            throw new BusinessException(
                    "Selected slot does not belong to this doctor");
        }

        // 8. Check slot availability
        if (slot.getStatus() != SlotStatus.AVAILABLE) {
            throw new BusinessException("Selected slot is not available");
        }

        // 9. Prevent duplicate booking
        if (appointmentRepository.findByDoctorSlotIdAndStatus(
                slot.getId(), AppointmentStatus.PENDING
        ).isPresent()
                || appointmentRepository.findByDoctorSlotIdAndStatus(
                slot.getId(), AppointmentStatus.CONFIRMED
        ).isPresent()) {

            throw new BusinessException("This slot is already booked");
        }

        // 10. Create appointment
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

        // 11. Save appointment
        Appointment savedAppointment =
                appointmentRepository.save(appointment);

        // 12. Update slot status
        slot.setStatus(SlotStatus.BOOKED);
        doctorSlotRepository.save(slot);

        // 13. Return response
        return mapToResponse(savedAppointment);
    }

    @Override
    @Transactional(readOnly = true)
    public AppointmentResponse getAppointmentById(Long appointmentId) {

        Appointment appointment = appointmentRepository
                .findById(appointmentId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Appointment not found with ID: "
                                + appointmentId));

        return mapToResponse(appointment);
    }

    @Override
    @Transactional(readOnly = true)
    public List<AppointmentResponse> getPatientAppointments(Long patientId) {

        // Check whether patient exists
        patientRepository.findById(patientId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Patient not found with ID: " + patientId));

        // Fetch patient's appointments
        List<Appointment> appointments =
                appointmentRepository.findByPatientId(patientId);

        // Convert entities into response DTOs
        return appointments.stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<AppointmentResponse> getDoctorAppointments(Long doctorId) {

        // Check whether doctor exists
        doctorRepository.findById(doctorId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Doctor not found with ID: " + doctorId));

        // Fetch doctor's appointments
        List<Appointment> appointments =
                appointmentRepository.findByDoctorId(doctorId);

        // Convert entities into response DTOs
        return appointments.stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Override
    @Transactional
    public AppointmentResponse cancelAppointment(Long appointmentId) {

        // Find appointment
        Appointment appointment = appointmentRepository
                .findById(appointmentId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Appointment not found with ID: " + appointmentId));

        // Check appointment status
        if (appointment.getStatus() == AppointmentStatus.CANCELLED) {
            throw new BusinessException("Appointment is already cancelled");
        }

        if (appointment.getStatus() == AppointmentStatus.COMPLETED) {
            throw new BusinessException("Completed appointment cannot be cancelled");
        }

        // Cancel appointment
        appointment.setStatus(AppointmentStatus.CANCELLED);

        // Make doctor slot available again
        DoctorSlot slot = appointment.getDoctorSlot();
        slot.setStatus(SlotStatus.AVAILABLE);

        // Save changes
        doctorSlotRepository.save(slot);

        Appointment updatedAppointment =
                appointmentRepository.save(appointment);

        return mapToResponse(updatedAppointment);
    }

    @Override
    @Transactional
    public AppointmentResponse confirmAppointment(Long appointmentId) {

        // Find appointment
        Appointment appointment = appointmentRepository
                .findById(appointmentId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Appointment not found with ID: " + appointmentId));

        // Check appointment status
        if (appointment.getStatus() != AppointmentStatus.PENDING) {
            throw new BusinessException(
                    "Only pending appointments can be confirmed");
        }

        // Confirm appointment
        appointment.setStatus(AppointmentStatus.CONFIRMED);

        // Save updated appointment
        Appointment updatedAppointment =
                appointmentRepository.save(appointment);

        return mapToResponse(updatedAppointment);
    }

    @Override
    @Transactional
    public AppointmentResponse completeAppointment(Long appointmentId) {

        // Find appointment
        Appointment appointment = appointmentRepository
                .findById(appointmentId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Appointment not found with ID: " + appointmentId));

        // Check appointment status
        if (appointment.getStatus() != AppointmentStatus.CONFIRMED) {
            throw new BusinessException(
                    "Only confirmed appointments can be completed");
        }

        // Update appointment status
        appointment.setStatus(AppointmentStatus.COMPLETED);

        // Save updated appointment
        Appointment updatedAppointment =
                appointmentRepository.save(appointment);

        return mapToResponse(updatedAppointment);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<AppointmentResponse> searchAppointments(
            Long patientId,
            Long doctorId,
            AppointmentStatus status,
            LocalDate date,
            Pageable pageable) {

        Page<Appointment> appointments =
                appointmentRepository.searchAppointments(
                        patientId,
                        doctorId,
                        status,
                        date,
                        pageable);

        return appointments.map(this::mapToResponse);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<AppointmentResponse> getAllAppointments(Pageable pageable) {

        return appointmentRepository.findAll(pageable)
                .map(this::mapToResponse);
    }

    @Override
    @Transactional(readOnly = true)
    public List<AppointmentResponse> getPatientCancelledAppointments(Long patientId) {

        // Check whether patient exists
        patientRepository.findById(patientId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Patient not found with ID: " + patientId));

        // Fetch cancelled appointments
        List<Appointment> appointments =
                appointmentRepository.findByPatientIdAndStatus(
                        patientId,
                        AppointmentStatus.CANCELLED
                );

        return appointments.stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<AppointmentResponse> getDoctorCancelledAppointments(Long doctorId) {

        // Check whether doctor exists
        doctorRepository.findById(doctorId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Doctor not found with ID: " + doctorId));

        // Fetch cancelled appointments
        List<Appointment> appointments =
                appointmentRepository.findByDoctorIdAndStatus(
                        doctorId,
                        AppointmentStatus.CANCELLED
                );

        return appointments.stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Override
    @Transactional
    public AppointmentResponse rescheduleAppointment(
            Long appointmentId,
            RescheduleAppointmentRequest request) {

        // 1. Find existing appointment
        Appointment appointment = appointmentRepository.findById(appointmentId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Appointment not found"));

        // 2. Prevent rescheduling cancelled appointments
        if (appointment.getStatus() == AppointmentStatus.CANCELLED) {
            throw new BusinessException(
                    "Cancelled appointment cannot be rescheduled");
        }

        // 3. Prevent rescheduling completed appointments
        if (appointment.getStatus() == AppointmentStatus.COMPLETED) {
            throw new BusinessException(
                    "Completed appointment cannot be rescheduled");
        }

        // 4. Get new doctor slot with database lock
        DoctorSlot newSlot = doctorSlotRepository
                .findByIdForUpdate(request.getNewDoctorSlotId())
                .orElseThrow(() ->
                        new ResourceNotFoundException("New doctor slot not found"));

        // 5. Prevent rescheduling to the same slot
        if (appointment.getDoctorSlot().getId()
                .equals(newSlot.getId())) {

            throw new BusinessException(
                    "Appointment is already booked for this slot");
        }

        // 6. Prevent booking for past dates
        if (newSlot.getSlotDate().isBefore(LocalDate.now())) {
            throw new BusinessException(
                    "Cannot reschedule appointment to a past date");
        }

        // 7. Prevent booking for past time slots
        if (newSlot.getSlotDate().isEqual(LocalDate.now())
                && !newSlot.getStartTime().isAfter(LocalTime.now())) {

            throw new BusinessException(
                    "Cannot reschedule appointment to a past time slot");
        }

        // 8. Check new slot belongs to the same doctor
        if (!newSlot.getDoctor().getId()
                .equals(appointment.getDoctor().getId())) {

            throw new BusinessException(
                    "Selected slot does not belong to the appointment doctor");
        }

        // 9. Check new slot availability
        if (newSlot.getStatus() != SlotStatus.AVAILABLE) {
            throw new BusinessException(
                    "Selected slot is not available");
        }

        // 10. Check duplicate active booking
        if (appointmentRepository.findByDoctorSlotIdAndStatus(
                newSlot.getId(), AppointmentStatus.PENDING).isPresent()
                || appointmentRepository.findByDoctorSlotIdAndStatus(
                newSlot.getId(), AppointmentStatus.CONFIRMED).isPresent()) {

            throw new BusinessException(
                    "Selected slot is already booked");
        }

        // 11. Get old slot
        DoctorSlot oldSlot = appointment.getDoctorSlot();

        // 12. Restore old slot availability
        oldSlot.setStatus(SlotStatus.AVAILABLE);

        doctorSlotRepository.save(oldSlot);

        // 13. Assign new slot
        appointment.setDoctorSlot(newSlot);
        appointment.setAppointmentDate(newSlot.getSlotDate());

        // 14. Update new slot status
        newSlot.setStatus(SlotStatus.BOOKED);

        doctorSlotRepository.save(newSlot);

        // 15. Save updated appointment
        Appointment updatedAppointment =
                appointmentRepository.save(appointment);

        // 16. Return response
        return mapToResponse(updatedAppointment);
    }

    @Override
    public List<AppointmentResponse> getTodayAppointmentsByDoctor(Long doctorId) {

        List<Appointment> appointments =
                appointmentRepository.findByDoctorIdAndAppointmentDate(
                        doctorId, LocalDate.now()
                );

        return appointments.stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Override
    public List<AppointmentResponse> getUpcomingAppointmentsByDoctor(Long doctorId) {

        List<Appointment> appointments =
                appointmentRepository.findByDoctorIdAndAppointmentDateAfter(
                        doctorId, LocalDate.now()
                );

        return appointments.stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Override
    public DoctorAppointmentCountResponse getDoctorAppointmentCounts(Long doctorId) {

        DoctorAppointmentCountResponse response = new DoctorAppointmentCountResponse();

        long pending = appointmentRepository.countByDoctorIdAndStatus(
                doctorId, AppointmentStatus.PENDING);

        long confirmed = appointmentRepository.countByDoctorIdAndStatus(
                doctorId, AppointmentStatus.CONFIRMED);

        long completed = appointmentRepository.countByDoctorIdAndStatus(
                doctorId, AppointmentStatus.COMPLETED);

        long cancelled = appointmentRepository.countByDoctorIdAndStatus(
                doctorId, AppointmentStatus.CANCELLED);

        response.setPending(pending);
        response.setConfirmed(confirmed);
        response.setCompleted(completed);
        response.setCancelled(cancelled);
        response.setTotal(pending + confirmed + completed + cancelled);

        return response;
    }

    @Override
    public DoctorDashboardResponse getDoctorDashboard(Long doctorId) {

        DoctorDashboardResponse response = new DoctorDashboardResponse();

        long pending = appointmentRepository.countByDoctorIdAndStatus(
                doctorId, AppointmentStatus.PENDING);

        long confirmed = appointmentRepository.countByDoctorIdAndStatus(
                doctorId, AppointmentStatus.CONFIRMED);

        long completed = appointmentRepository.countByDoctorIdAndStatus(
                doctorId, AppointmentStatus.COMPLETED);

        long cancelled = appointmentRepository.countByDoctorIdAndStatus(
                doctorId, AppointmentStatus.CANCELLED);

        long today = appointmentRepository
                .findByDoctorIdAndAppointmentDate(
                        doctorId, LocalDate.now()).size();

        long upcoming = appointmentRepository
                .findByDoctorIdAndAppointmentDateAfter(
                        doctorId, LocalDate.now()).size();

        response.setTotalAppointments(pending + confirmed + completed + cancelled);
        response.setTodayAppointments(today);
        response.setUpcomingAppointments(upcoming);

        response.setPendingAppointments(pending);
        response.setConfirmedAppointments(confirmed);
        response.setCompletedAppointments(completed);
        response.setCancelledAppointments(cancelled);

        return response;
    }

    @Override
    public List<AppointmentResponse> getTodayAppointmentsByPatient(Long patientId) {

        List<Appointment> appointments =
                appointmentRepository.findByPatientIdAndAppointmentDate(
                        patientId, LocalDate.now()
                );

        return appointments.stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Override
    public List<AppointmentResponse> getUpcomingAppointmentsByPatient(Long patientId) {

        List<Appointment> appointments =
                appointmentRepository.findByPatientIdAndAppointmentDateAfter(
                        patientId, LocalDate.now()
                );

        return appointments.stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Override
    public PatientAppointmentCountResponse getPatientAppointmentCounts(Long patientId) {

        PatientAppointmentCountResponse response =
                new PatientAppointmentCountResponse();

        long pending = appointmentRepository.countByPatientIdAndStatus(
                patientId, AppointmentStatus.PENDING);

        long confirmed = appointmentRepository.countByPatientIdAndStatus(
                patientId, AppointmentStatus.CONFIRMED);

        long completed = appointmentRepository.countByPatientIdAndStatus(
                patientId, AppointmentStatus.COMPLETED);

        long cancelled = appointmentRepository.countByPatientIdAndStatus(
                patientId, AppointmentStatus.CANCELLED);

        response.setPending(pending);
        response.setConfirmed(confirmed);
        response.setCompleted(completed);
        response.setCancelled(cancelled);
        response.setTotal(pending + confirmed + completed + cancelled);

        return response;
    }

    @Override
    public PatientDashboardResponse getPatientDashboard(Long patientId) {

        PatientDashboardResponse response = new PatientDashboardResponse();

        long pending = appointmentRepository.countByPatientIdAndStatus(
                patientId, AppointmentStatus.PENDING);

        long confirmed = appointmentRepository.countByPatientIdAndStatus(
                patientId, AppointmentStatus.CONFIRMED);

        long completed = appointmentRepository.countByPatientIdAndStatus(
                patientId, AppointmentStatus.COMPLETED);

        long cancelled = appointmentRepository.countByPatientIdAndStatus(
                patientId, AppointmentStatus.CANCELLED);

        long today = appointmentRepository
                .findByPatientIdAndAppointmentDate(
                        patientId, LocalDate.now()).size();

        long upcoming = appointmentRepository
                .findByPatientIdAndAppointmentDateAfter(
                        patientId, LocalDate.now()).size();

        response.setTotalAppointments(pending + confirmed + completed + cancelled);
        response.setTodayAppointments(today);
        response.setUpcomingAppointments(upcoming);

        response.setPendingAppointments(pending);
        response.setConfirmedAppointments(confirmed);
        response.setCompletedAppointments(completed);
        response.setCancelledAppointments(cancelled);

        return response;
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
