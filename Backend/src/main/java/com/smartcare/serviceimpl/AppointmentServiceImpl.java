package com.smartcare.serviceimpl;

import com.smartcare.dto.*;
import com.smartcare.entity.*;
import com.smartcare.enums.AppointmentStatus;
import com.smartcare.enums.DoctorApprovalStatus;
import com.smartcare.enums.Role;
import com.smartcare.enums.SlotStatus;
import com.smartcare.exception.BusinessException;
import com.smartcare.exception.ResourceNotFoundException;
import com.smartcare.repository.*;
import com.smartcare.service.AppointmentService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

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
    private final UserRepository userRepository;
    private final DoctorAvailabilityRepository availabilityRepository;
    private final AvailabilityService availabilityService;

    @Override
    @Transactional
    public AppointmentResponse bookAppointment(AppointmentRequest request) {

        if (request == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Appointment request cannot be empty"
            );
        }

        // 1. Validate patient
        Patient patient = getAuthenticatedPatient();

        if (!patient.getId().equals(request.getPatientId())) {
            throw new BusinessException(
                    "You cannot book an appointment for another patient");
        }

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

        // 9. Prevent duplicate active booking
        boolean alreadyBooked =
                appointmentRepository.existsByDoctorSlotIdAndStatusIn(
                        slot.getId(),
                        List.of(
                                AppointmentStatus.PENDING,
                                AppointmentStatus.CONFIRMED
                        )
                );

        if (alreadyBooked) {
            throw new BusinessException(
                    "This slot already has an active appointment"
            );
        }

        // 10. Create appointment
        ensurePatientIsFree(patient.getId(), slot, null);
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

        // 1. Find appointment
        Appointment appointment = appointmentRepository
                .findById(appointmentId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Appointment not found with ID: " + appointmentId));

        // 2. Get authenticated user
        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();

        String role = authentication.getAuthorities()
                .stream()
                .map(GrantedAuthority::getAuthority)
                .findFirst()
                .orElse("");

        // 3. Validate patient ownership
        if (role.equals("ROLE_PATIENT")) {

            Patient authenticatedPatient = getAuthenticatedPatient();

            if (!authenticatedPatient.getId()
                    .equals(appointment.getPatient().getId())) {

                throw new AccessDeniedException(
                        "You are not authorized to view this appointment");
            }
        }

        // 4. Validate doctor ownership
        else if (role.equals("ROLE_DOCTOR")) {

            Doctor authenticatedDoctor = getAuthenticatedDoctor();

            if (!authenticatedDoctor.getId()
                    .equals(appointment.getDoctor().getId())) {

                throw new AccessDeniedException(
                        "You are not authorized to view this appointment");
            }
        }

        // 5. Return appointment
        return mapToResponse(appointment);
    }

    @Override
    @Transactional(readOnly = true)
    public List<AppointmentResponse> getPatientAppointments(Long patientId) {

        // Verify patient exists
        patientRepository.findById(patientId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Patient not found with ID: " + patientId
                        ));

        // Fetch patient's appointments
        List<Appointment> appointments =
                appointmentRepository.findByPatientId(patientId);

        return appointments.stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<AppointmentResponse> getDoctorAppointments(Long doctorId) {
        // Verify doctor exists
        doctorRepository.findById(doctorId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Doctor not found with ID: " + doctorId
                        ));

        // Fetch doctor's appointments
        List<Appointment> appointments =
                appointmentRepository.findByDoctorId(doctorId);

        return appointments.stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Override
    @Transactional
    public AppointmentResponse cancelAppointment(Long appointmentId) {

        // 1. Find appointment
        Appointment appointment = appointmentRepository
                .findByIdForUpdate(appointmentId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Appointment not found with ID: " + appointmentId));

        // 2. Get authenticated user and role
        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();

        String role = authentication.getAuthorities()
                .stream()
                .map(GrantedAuthority::getAuthority)
                .findFirst()
                .orElse("");

        // 3. Validate ownership based on role
        if (role.equals("ROLE_PATIENT")) {

            Patient authenticatedPatient = getAuthenticatedPatient();

            if (!authenticatedPatient.getId()
                    .equals(appointment.getPatient().getId())) {

                throw new AccessDeniedException(
                        "You are not authorized to cancel this appointment");
            }

        } else if (role.equals("ROLE_DOCTOR")) {

            Doctor authenticatedDoctor = getAuthenticatedDoctor();

            if (!authenticatedDoctor.getId()
                    .equals(appointment.getDoctor().getId())) {

                throw new AccessDeniedException(
                        "You are not authorized to cancel this appointment");
            }

        } else if (!role.equals("ROLE_ADMIN")) {

            throw new AccessDeniedException(
                    "You are not authorized to cancel this appointment");
        }

        // 4. Check appointment status
        if (appointment.getStatus() == AppointmentStatus.CANCELLED) {
            throw new BusinessException(
                    "Appointment is already cancelled"
            );
        }

        if (appointment.getStatus() == AppointmentStatus.COMPLETED) {
            throw new BusinessException(
                    "Completed appointment cannot be cancelled"
            );
        }

        if (appointment.getStatus() == AppointmentStatus.RESCHEDULED) {
            throw new BusinessException("This appointment was already rescheduled");
        }
        if (appointment.getStatus() == AppointmentStatus.REJECTED) {
            throw new BusinessException(
                    "Rejected appointment cannot be cancelled"
            );
        }

        // Prevent cancellation of past appointments
        if (appointment.getAppointmentDate().isBefore(LocalDate.now())) {
            throw new BusinessException(
                    "Past appointments cannot be cancelled"
            );
        }

        // 5. Cancel appointment
        appointment.setStatus(AppointmentStatus.CANCELLED);

        // 6. Release the booked doctor slot
        Long slotId = appointment.getDoctorSlot().getId();

        releaseBookedSlot(slotId);

        // 7. Save updated appointment
        Appointment updatedAppointment =
                appointmentRepository.save(appointment);

        return mapToResponse(updatedAppointment);
    }

    @Override
    @Transactional
    public AppointmentResponse confirmAppointment(Long appointmentId) {

        // 1. Find appointment
        Appointment appointment = appointmentRepository
                .findByIdForUpdate(appointmentId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Appointment not found with ID: " + appointmentId));

        // 2. Get authenticated user and role
        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();

        String role = authentication.getAuthorities()
                .stream()
                .map(GrantedAuthority::getAuthority)
                .findFirst()
                .orElse("");

        // 3. Validate doctor ownership or ADMIN access
        if (role.equals("ROLE_DOCTOR")) {

            Doctor authenticatedDoctor = getAuthenticatedDoctor();

            if (!authenticatedDoctor.getId()
                    .equals(appointment.getDoctor().getId())) {

                throw new AccessDeniedException(
                        "You are not authorized to confirm this appointment");
            }

        } else if (!role.equals("ROLE_ADMIN")) {

            throw new AccessDeniedException(
                    "You are not authorized to confirm this appointment");
        }

        // 4. Check appointment status
        if (appointment.getStatus() != AppointmentStatus.PENDING) {
            throw new BusinessException(
                    "Only pending appointments can be confirmed");
        }

        // 5. Confirm appointment
        appointment.setStatus(AppointmentStatus.CONFIRMED);

        // 6. Save updated appointment
        Appointment updatedAppointment =
                appointmentRepository.save(appointment);

        return mapToResponse(updatedAppointment);
    }

    @Override
    @Transactional
    public AppointmentResponse rejectAppointment(Long appointmentId) {

        // 1. Find and lock appointment
        Appointment appointment = appointmentRepository
                .findByIdForUpdate(appointmentId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Appointment not found with ID: " + appointmentId));

        // 2. Get authenticated user and role
        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();

        String role = authentication.getAuthorities()
                .stream()
                .map(GrantedAuthority::getAuthority)
                .findFirst()
                .orElse("");

        // 3. Validate doctor ownership or ADMIN access
        if (role.equals("ROLE_DOCTOR")) {

            Doctor authenticatedDoctor = getAuthenticatedDoctor();

            if (!authenticatedDoctor.getId()
                    .equals(appointment.getDoctor().getId())) {

                throw new AccessDeniedException(
                        "You are not authorized to reject this appointment");
            }

        } else if (!role.equals("ROLE_ADMIN")) {

            throw new AccessDeniedException(
                    "You are not authorized to reject this appointment");
        }

        // 4. Only pending appointments can be rejected
        if (appointment.getStatus() != AppointmentStatus.PENDING) {
            throw new BusinessException(
                    "Only pending appointments can be rejected");
        }

        // 5. Release the booked doctor slot
        Long slotId = appointment.getDoctorSlot().getId();

        releaseBookedSlot(slotId);

        // 6. Update appointment status
        appointment.setStatus(AppointmentStatus.REJECTED);

        Appointment updatedAppointment =
                appointmentRepository.save(appointment);

        return mapToResponse(updatedAppointment);
    }

    @Override
    @Transactional
    public AppointmentResponse completeAppointment(Long appointmentId) {


        // 1. Find appointment
        Appointment appointment = appointmentRepository
                .findByIdForUpdate(appointmentId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Appointment not found with ID: " + appointmentId));

        // 2. Get authenticated user and role
        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();

        String role = authentication.getAuthorities()
                .stream()
                .map(GrantedAuthority::getAuthority)
                .findFirst()
                .orElse("");

        // 3. Validate doctor ownership or ADMIN access
        if (role.equals("ROLE_DOCTOR")) {

            Doctor authenticatedDoctor = getAuthenticatedDoctor();

            if (!authenticatedDoctor.getId()
                    .equals(appointment.getDoctor().getId())) {

                throw new AccessDeniedException(
                        "You are not authorized to complete this appointment");
            }

        } else if (!role.equals("ROLE_ADMIN")) {

            throw new AccessDeniedException(
                    "You are not authorized to complete this appointment");
        }

        // 4. Check appointment status
        if (appointment.getStatus() != AppointmentStatus.CONFIRMED) {
            throw new BusinessException(
                    "Only confirmed appointments can be completed");
        }

        if (appointment.getAppointmentDate().isAfter(LocalDate.now())) {
            throw new BusinessException(
                    "Future appointments cannot be completed"
            );
        }

        // 5. Update appointment status
        if (!hasStarted(appointment)) {
            throw new com.smartcare.exception.BusinessException("An appointment can be completed only after its start time");
        }
        appointment.setStatus(AppointmentStatus.COMPLETED);

        // 6. Save updated appointment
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
        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();

        String role = authentication.getAuthorities()
                .stream()
                .map(GrantedAuthority::getAuthority)
                .findFirst()
                .orElse("");

        // Allow only ADMIN or the owning PATIENT
        if (role.equals("ROLE_PATIENT")) {

            Patient authenticatedPatient = getAuthenticatedPatient();

            if (!authenticatedPatient.getId().equals(patientId)) {
                throw new AccessDeniedException(
                        "You are not authorized to access another patient's appointments");
            }

        } else if (!role.equals("ROLE_ADMIN")) {

            throw new AccessDeniedException(
                    "You are not authorized to access these appointments");
        }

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
        // 1. Get authenticated user and role
        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();

        String role = authentication.getAuthorities()
                .stream()
                .map(GrantedAuthority::getAuthority)
                .findFirst()
                .orElse("");

        // 2. Validate doctor ownership or ADMIN access
        if (role.equals("ROLE_DOCTOR")) {

            Doctor authenticatedDoctor = getAuthenticatedDoctor();

            if (!authenticatedDoctor.getId().equals(doctorId)) {
                throw new AccessDeniedException(
                        "You are not authorized to access another doctor's appointments");
            }

        } else if (!role.equals("ROLE_ADMIN")) {

            throw new AccessDeniedException(
                    "You are not authorized to access these appointments");
        }

        // 3. Check whether doctor exists
        doctorRepository.findById(doctorId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Doctor not found with ID: " + doctorId));

        // 4. Fetch cancelled appointments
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

        if (request == null || request.getNewDoctorSlotId() == null) {
            throw new BusinessException(
                    "New doctor slot ID is required"
            );
        }

        // 1. Find existing appointment
        Appointment appointment = appointmentRepository
                .findByIdForUpdate(appointmentId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Appointment not found"));

        // 2. Get authenticated user and role
        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();

        String role = authentication.getAuthorities()
                .stream()
                .map(GrantedAuthority::getAuthority)
                .findFirst()
                .orElse("");

        // 3. Validate patient ownership or ADMIN access
        if (role.equals("ROLE_PATIENT")) {

            Patient authenticatedPatient = getAuthenticatedPatient();

            if (!authenticatedPatient.getId()
                    .equals(appointment.getPatient().getId())) {

                throw new AccessDeniedException(
                        "You are not authorized to reschedule this appointment");
            }

        } else if (!role.equals("ROLE_ADMIN")) {

            throw new AccessDeniedException(
                    "You are not authorized to reschedule this appointment");
        }

        // 4. Prevent rescheduling cancelled appointments
        if (appointment.getStatus() == AppointmentStatus.CANCELLED) {
            throw new BusinessException(
                    "Cancelled appointment cannot be rescheduled");
        }

        // 5. Prevent rescheduling completed appointments
        if (appointment.getStatus() == AppointmentStatus.COMPLETED) {
            throw new BusinessException(
                    "Completed appointment cannot be rescheduled");
        }

        // 6. Prevent rescheduling rejected appointments
        if (appointment.getStatus() == AppointmentStatus.RESCHEDULED) {
            throw new BusinessException("This appointment was already rescheduled");
        }
        if (appointment.getStatus() == AppointmentStatus.REJECTED) {
            throw new BusinessException(
                    "Rejected appointment cannot be rescheduled"
            );
        }

        // 7. Prevent rescheduling past appointments
        if (appointment.getAppointmentDate().isBefore(LocalDate.now())) {
            throw new BusinessException(
                    "Past appointments cannot be rescheduled"
            );
        }

        // Prevent rescheduling after the original appointment time
        if (appointment.getAppointmentDate().isEqual(LocalDate.now())
                && !appointment.getDoctorSlot().getStartTime()
                .isAfter(LocalTime.now())) {

            throw new BusinessException(
                    "Appointments whose scheduled time has passed cannot be rescheduled"
            );
        }

        // 8. Find and lock the new doctor slot
        Long newSlotId = request.getNewDoctorSlotId();

        DoctorSlot newSlot = doctorSlotRepository
                .findByIdForUpdate(newSlotId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "New doctor slot not found with ID: " + newSlotId));

        // Prevent rescheduling to the same slot
        if (appointment.getDoctorSlot().getId().equals(newSlot.getId())) {
            throw new BusinessException(
                    "Appointment is already booked for this slot");
        }

        // 9. Prevent booking for past dates
        if (newSlot.getSlotDate().isBefore(LocalDate.now())) {
            throw new BusinessException(
                    "Cannot reschedule appointment to a past date");
        }

        // 10. Prevent booking for past time slots
        if (newSlot.getSlotDate().isEqual(LocalDate.now())
                && !newSlot.getStartTime().isAfter(LocalTime.now())) {

            throw new BusinessException(
                    "Cannot reschedule appointment to a past time slot");
        }

        // 11. Check new slot belongs to the same doctor
        if (!newSlot.getDoctor().getId()
                .equals(appointment.getDoctor().getId())) {

            throw new BusinessException(
                    "Selected slot does not belong to the appointment doctor");
        }

        // 12. Check new slot availability
        if (newSlot.getStatus() != SlotStatus.AVAILABLE) {
            throw new BusinessException(
                    "Selected slot is not available");
        }

        // 13. Check duplicate active booking
        boolean alreadyBooked =
                appointmentRepository.existsByDoctorSlotIdAndStatusIn(
                        newSlot.getId(),
                        List.of(
                                AppointmentStatus.PENDING,
                                AppointmentStatus.CONFIRMED
                        )
                );

        if (alreadyBooked) {
            throw new BusinessException(
                    "Selected slot already has an active appointment"
            );
        }

        // 14. Doctor must still be approved
        if (appointment.getDoctor().getApprovalStatus()
                != DoctorApprovalStatus.APPROVED) {
            throw new BusinessException("Doctor is not approved");
        }

        // 15. Cancel the old appointment and release its slot
        ensurePatientIsFree(appointment.getPatient().getId(), newSlot, appointmentId);
        releaseBookedSlot(appointment.getDoctorSlot().getId());
        appointment.setStatus(AppointmentStatus.RESCHEDULED);
        appointmentRepository.save(appointment);

        // 16. Create a new booking, which the doctor has to confirm again
        Appointment newAppointment = new Appointment();
        newAppointment.setAppointmentNumber(
                "APT-" + UUID.randomUUID().toString()
                        .substring(0, 8).toUpperCase());
        newAppointment.setPatient(appointment.getPatient());
        newAppointment.setDoctor(appointment.getDoctor());
        newAppointment.setDoctorSlot(newSlot);
        newAppointment.setAppointmentDate(newSlot.getSlotDate());
        newAppointment.setConsultationFee(appointment.getConsultationFee());
        newAppointment.setReason(appointment.getReason());
        newAppointment.setStatus(AppointmentStatus.PENDING);

        // 17. Update new slot status
        newSlot.setStatus(SlotStatus.BOOKED);
        doctorSlotRepository.save(newSlot);

        // 18. Return the new appointment
        return mapToResponse(appointmentRepository.save(newAppointment));
    }

    @Override
    public List<AppointmentResponse> getTodayAppointmentsByDoctor(Long doctorId) {
        validateDoctorAccess(doctorId);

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
        validateDoctorAccess(doctorId);

        List<Appointment> appointments =
                findUpcomingForDoctor(doctorId);

        return appointments.stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Override
    public DoctorAppointmentCountResponse getDoctorAppointmentCounts(Long doctorId) {
        validateDoctorAccess(doctorId);

        DoctorAppointmentCountResponse response = new DoctorAppointmentCountResponse();

        long pending = appointmentRepository.countByDoctorIdAndStatus(
                doctorId, AppointmentStatus.PENDING);

        long confirmed = appointmentRepository.countByDoctorIdAndStatus(
                doctorId, AppointmentStatus.CONFIRMED);

        long completed = appointmentRepository.countByDoctorIdAndStatus(
                doctorId, AppointmentStatus.COMPLETED);

        long cancelled = appointmentRepository.countByDoctorIdAndStatus(
                doctorId, AppointmentStatus.CANCELLED);

        long rejected = appointmentRepository.countByDoctorIdAndStatus(
                doctorId, AppointmentStatus.REJECTED);

        response.setPending(pending);
        response.setConfirmed(confirmed);
        response.setCompleted(completed);
        response.setCancelled(cancelled);
        response.setRejected(rejected);
        response.setTotal(pending + confirmed + completed + cancelled + rejected);

        return response;
    }

    @Override
    public DoctorDashboardResponse getDoctorDashboard(Long doctorId) {
        validateDoctorAccess(doctorId);

        DoctorDashboardResponse response = new DoctorDashboardResponse();

        long pending = appointmentRepository.countByDoctorIdAndStatus(
                doctorId, AppointmentStatus.PENDING);

        long confirmed = appointmentRepository.countByDoctorIdAndStatus(
                doctorId, AppointmentStatus.CONFIRMED);

        long completed = appointmentRepository.countByDoctorIdAndStatus(
                doctorId, AppointmentStatus.COMPLETED);

        long cancelled = appointmentRepository.countByDoctorIdAndStatus(
                doctorId, AppointmentStatus.CANCELLED);

        long rejected = appointmentRepository.countByDoctorIdAndStatus(
                doctorId, AppointmentStatus.REJECTED);

        // Cancelled and rejected appointments are not counted for today
        long today = appointmentRepository
                .findByDoctorIdAndAppointmentDate(doctorId, LocalDate.now())
                .stream()
                .filter(a -> a.getStatus() != AppointmentStatus.CANCELLED
                        && a.getStatus() != AppointmentStatus.REJECTED
                        && a.getStatus() != AppointmentStatus.RESCHEDULED)
                .count();

        long upcoming = findUpcomingForDoctor(doctorId).size();

        Doctor doctor = doctorRepository.findById(doctorId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Doctor not found"));

        response.setConsultationFee(doctor.getConsultationFee());
        response.setWeeklyAvailability(availabilityService.get(doctorId));

        response.setTodayAppointments(today);
        response.setUpcomingAppointments(upcoming);

        response.setPendingAppointments(pending);
        response.setConfirmedAppointments(confirmed);
        response.setCompletedAppointments(completed);
        response.setCancelledAppointments(cancelled);
        response.setRejectedAppointments(rejected);

        response.setTotalAppointments(pending + confirmed + completed + cancelled + rejected);

        return response;
    }

    @Override
    public List<AppointmentResponse> getTodayAppointmentsByPatient(Long patientId) {
        validatePatientAccess(patientId);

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
        validatePatientAccess(patientId);

        List<Appointment> appointments =
                findUpcomingForPatient(patientId);

        return appointments.stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<AppointmentResponse> getPastAppointmentsByPatient(Long patientId) {

        validatePatientAccess(patientId);

        return findPastForPatient(patientId).stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Override
    public PatientAppointmentCountResponse getPatientAppointmentCounts(Long patientId) {
        validatePatientAccess(patientId);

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

        long rejected = appointmentRepository.countByPatientIdAndStatus(
                patientId, AppointmentStatus.REJECTED);

        response.setPending(pending);
        response.setConfirmed(confirmed);
        response.setCompleted(completed);
        response.setCancelled(cancelled);
        response.setRejected(rejected);
        response.setTotal(pending + confirmed + completed + cancelled + rejected);

        return response;
    }

    @Override
    public PatientDashboardResponse getPatientDashboard(Long patientId) {
        validatePatientAccess(patientId);

        PatientDashboardResponse response = new PatientDashboardResponse();

        long pending = appointmentRepository.countByPatientIdAndStatus(
                patientId, AppointmentStatus.PENDING);

        long confirmed = appointmentRepository.countByPatientIdAndStatus(
                patientId, AppointmentStatus.CONFIRMED);

        long completed = appointmentRepository.countByPatientIdAndStatus(
                patientId, AppointmentStatus.COMPLETED);

        long cancelled = appointmentRepository.countByPatientIdAndStatus(
                patientId, AppointmentStatus.CANCELLED);

        long rejected = appointmentRepository.countByPatientIdAndStatus(
                patientId, AppointmentStatus.REJECTED);

        // Cancelled and rejected appointments are not counted for today
        long today = appointmentRepository
                .findByPatientIdAndAppointmentDate(patientId, LocalDate.now())
                .stream()
                .filter(a -> a.getStatus() != AppointmentStatus.CANCELLED
                        && a.getStatus() != AppointmentStatus.REJECTED
                        && a.getStatus() != AppointmentStatus.RESCHEDULED)
                .count();

        long upcoming = findUpcomingForPatient(patientId).size();

        response.setPastAppointments(findPastForPatient(patientId).size());

        response.setTotalAppointments(pending + confirmed + completed + cancelled + rejected);
        response.setTodayAppointments(today);
        response.setUpcomingAppointments(upcoming);

        response.setPendingAppointments(pending);
        response.setConfirmedAppointments(confirmed);
        response.setCompletedAppointments(completed);
        response.setCancelledAppointments(cancelled);
        response.setRejectedAppointments(rejected);

        return response;
    }

    // A patient cannot be in two places at once
    private void ensurePatientIsFree(Long patientId, DoctorSlot slot, Long ignoreAppointmentId) {
        boolean clash = appointmentRepository
                .findByPatientIdAndAppointmentDate(patientId, slot.getSlotDate())
                .stream()
                .filter(a -> !a.getId().equals(ignoreAppointmentId))
                .filter(a -> a.getStatus() == AppointmentStatus.PENDING
                        || a.getStatus() == AppointmentStatus.CONFIRMED)
                .anyMatch(a -> a.getDoctorSlot().getStartTime().isBefore(slot.getEndTime())
                        && a.getDoctorSlot().getEndTime().isAfter(slot.getStartTime()));
        if (clash) {
            throw new BusinessException("This patient already has another appointment at that time");
        }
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
        var doctor = appointment.getDoctor();
        response.setStartTime(appointment.getDoctorSlot().getStartTime());
        response.setEndTime(appointment.getDoctorSlot().getEndTime());
        response.setSpecialization(doctor.getSpecialization().getName());
        response.setClinicName(doctor.getClinicName());
        response.setClinicAddress(doctor.getClinicAddress());
        response.setCity(doctor.getCity());
        response.setDoctorMobile(doctor.getUser().getMobile());

        return response;
    }

    private String getAuthenticatedEmail() {

        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();

        if (authentication == null ||
                !authentication.isAuthenticated()) {

            throw new BusinessException("User is not authenticated");
        }

        return authentication.getName();
    }

    private Patient getAuthenticatedPatient() {

        String email = getAuthenticatedEmail();

        Patient patient = patientRepository.findByUserEmail(email)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Patient profile not found"));

        return patient;
    }

    private boolean hasRole(String role) {

        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();

        return authentication != null
                && authentication.getAuthorities().stream()
                .anyMatch(authority ->
                        authority.getAuthority().equals("ROLE_" + role));
    }

    private void validateDoctorAccess(Long doctorId) {

        // Admin can access any doctor's dashboard
        if (hasRole("ADMIN")) {
            return;
        }

        // Only the owning doctor can access their dashboard
        if (!hasRole("DOCTOR")) {
            throw new AccessDeniedException(
                    "You are not authorized to access doctor appointments"
            );
        }

        Doctor authenticatedDoctor = getAuthenticatedDoctor();

        if (!authenticatedDoctor.getId().equals(doctorId)) {
            throw new AccessDeniedException(
                    "You are not authorized to access another doctor's appointments"
            );
        }
    }

    private void validatePatientAccess(Long patientId) {

        // Admin can access any patient's dashboard
        if (hasRole("ADMIN")) {
            return;
        }

        // Only the owning patient can access their dashboard
        if (!hasRole("PATIENT")) {
            throw new AccessDeniedException(
                    "You are not authorized to access patient appointments"
            );
        }

        Patient authenticatedPatient = getAuthenticatedPatient();

        if (!authenticatedPatient.getId().equals(patientId)) {
            throw new AccessDeniedException(
                    "You are not authorized to access another patient's appointments"
            );
        }
    }

    private Doctor getAuthenticatedDoctor() {

        String email = getAuthenticatedEmail();

        return doctorRepository.findByUserEmail(email)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Doctor profile not found"));
    }

    @Override
    @Transactional(readOnly = true)
    public List<AppointmentResponse> getPatientRejectedAppointments(Long patientId) {

        Patient patient = patientRepository.findById(patientId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Patient not found"));

        String email = getAuthenticatedEmail();
        User user = userRepository.findByEmail(email)
                .orElseThrow(() ->
                        new ResourceNotFoundException("User not found"));

        if (user.getRole() != Role.ADMIN &&
                !patient.getUser().getEmail().equals(email)) {
            throw new AccessDeniedException(
                    "You are not allowed to view these appointments");
        }

        return appointmentRepository
                .findByPatientIdAndStatus(patientId, AppointmentStatus.REJECTED)
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<AppointmentResponse> getDoctorRejectedAppointments(Long doctorId) {

        Doctor doctor = doctorRepository.findById(doctorId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Doctor not found"));

        String email = getAuthenticatedEmail();
        User user = userRepository.findByEmail(email)
                .orElseThrow(() ->
                        new ResourceNotFoundException("User not found"));

        if (user.getRole() != Role.ADMIN &&
                !doctor.getUser().getEmail().equals(email)) {
            throw new AccessDeniedException(
                    "You are not allowed to view these appointments");
        }

        return appointmentRepository
                .findByDoctorIdAndStatus(doctorId, AppointmentStatus.REJECTED)
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    private void releaseBookedSlot(Long slotId) {

        DoctorSlot slot = doctorSlotRepository
                .findByIdForUpdate(slotId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Doctor slot not found with ID: " + slotId
                        ));

        if (slot.getStatus() != SlotStatus.BOOKED) {
            throw new BusinessException(
                    "Cannot release slot because it is not in BOOKED status"
            );
        }

        // A slot outside the current weekly schedule must not be offered again
        slot.setStatus(slot.isManual() || isInSchedule(slot)
                ? SlotStatus.AVAILABLE
                : SlotStatus.BLOCKED);

        doctorSlotRepository.save(slot);
    }

    // Pending or confirmed appointments that have not started yet
    private List<Appointment> findUpcomingForDoctor(Long doctorId) {
        LocalDate today = LocalDate.now();
        LocalTime now = LocalTime.now();

        return appointmentRepository.findByDoctorId(doctorId)
                .stream()
                .filter(a -> a.getStatus() == AppointmentStatus.PENDING
                        || a.getStatus() == AppointmentStatus.CONFIRMED)
                .filter(a -> a.getAppointmentDate().isAfter(today)
                        || (a.getAppointmentDate().isEqual(today)
                        && a.getDoctorSlot().getStartTime().isAfter(now)))
                .sorted(java.util.Comparator
                        .comparing(Appointment::getAppointmentDate)
                        .thenComparing(a -> a.getDoctorSlot().getStartTime()))
                .toList();
    }

    private java.util.Comparator<Appointment> byDateAndTime() {
        return java.util.Comparator
                .comparing(Appointment::getAppointmentDate)
                .thenComparing(a -> a.getDoctorSlot().getStartTime());
    }

    private boolean hasStarted(Appointment appointment) {
        LocalDate today = LocalDate.now();

        return appointment.getAppointmentDate().isBefore(today)
                || (appointment.getAppointmentDate().isEqual(today)
                && !appointment.getDoctorSlot().getStartTime().isAfter(LocalTime.now()));
    }

    // Pending or confirmed appointments that have not started yet
    private List<Appointment> findUpcomingForPatient(Long patientId) {
        return appointmentRepository.findByPatientId(patientId)
                .stream()
                .filter(a -> a.getStatus() == AppointmentStatus.PENDING
                        || a.getStatus() == AppointmentStatus.CONFIRMED)
                .filter(a -> !hasStarted(a))
                .sorted(byDateAndTime())
                .toList();
    }

    // Time has passed; cancelled and rejected have their own lists
    private List<Appointment> findPastForPatient(Long patientId) {
        return appointmentRepository.findByPatientId(patientId)
                .stream()
                .filter(a -> a.getStatus() != AppointmentStatus.CANCELLED
                        && a.getStatus() != AppointmentStatus.REJECTED
                        && a.getStatus() != AppointmentStatus.RESCHEDULED)
                .filter(this::hasStarted)
                .sorted(byDateAndTime().reversed())
                .toList();
    }

    // True if the doctor has no weekly schedule, or the slot fits in it
    private boolean isInSchedule(DoctorSlot slot) {
        List<DoctorAvailability> week =
                availabilityRepository.findByDoctorId(slot.getDoctor().getId());

        if (week.isEmpty()) {
            return true;
        }

        return week.stream().anyMatch(day -> {
            if (day.getDayOfWeek() != slot.getSlotDate().getDayOfWeek()
                    || slot.getStartTime().isBefore(day.getStartTime())
                    || slot.getEndTime().isAfter(day.getEndTime())) {
                return false;
            }
            long fromStart = java.time.Duration
                    .between(day.getStartTime(), slot.getStartTime()).toMinutes();
            long length = java.time.Duration
                    .between(slot.getStartTime(), slot.getEndTime()).toMinutes();

            return length == day.getSlotMinutes()
                    && fromStart % day.getSlotMinutes() == 0;
        });
    }
}
