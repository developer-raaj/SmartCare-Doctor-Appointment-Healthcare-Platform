package com.smartcare.serviceimpl;

import com.smartcare.repository.AppointmentRepository;
import com.smartcare.dto.DoctorSlotRequest;
import com.smartcare.dto.DoctorSlotResponse;
import com.smartcare.entity.Doctor;
import com.smartcare.entity.DoctorSlot;
import com.smartcare.enums.DoctorApprovalStatus;
import com.smartcare.enums.SlotStatus;
import com.smartcare.repository.DoctorRepository;
import com.smartcare.repository.DoctorSlotRepository;
import com.smartcare.service.DoctorSlotService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.List;

@Service
@RequiredArgsConstructor
public class DoctorSlotServiceImpl implements DoctorSlotService {

    private final DoctorSlotRepository doctorSlotRepository;
    private final DoctorRepository doctorRepository;
    private final AppointmentRepository appointmentRepository;

    // Create doctor availability slot
    @Transactional
    public DoctorSlotResponse createSlot(
            Long doctorId,
            DoctorSlotRequest request) {

        if (request == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Slot details are required"
            );
        }

        Doctor doctor = doctorRepository.findById(doctorId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Doctor not found with ID: " + doctorId
                ));

        if (doctor.getApprovalStatus()
                != DoctorApprovalStatus.APPROVED) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Only approved doctors can create slots"
            );
        }

        if (request.getSlotDate() == null ||
                request.getStartTime() == null ||
                request.getEndTime() == null) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Date, start time and end time are required"
            );
        }

        if (request.getSlotDate().isBefore(LocalDate.now())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Cannot create slots for past dates"
            );
        }
        if (request.getSlotDate().isEqual(LocalDate.now()) && !request.getStartTime().isAfter(java.time.LocalTime.now())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "That time has already passed today");
        }

        if (!request.getEndTime().isAfter(request.getStartTime())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "End time must be after start time"
            );
        }

        boolean overlapping =
                doctorSlotRepository.existsOverlappingSlot(
                        doctorId,
                        request.getSlotDate(),
                        request.getStartTime(),
                        request.getEndTime()
                );

        if (overlapping) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Slot overlaps with an existing slot"
            );
        }

        DoctorSlot slot = new DoctorSlot();

        slot.setDoctor(doctor);
        slot.setSlotDate(request.getSlotDate());
        slot.setStartTime(request.getStartTime());
        slot.setEndTime(request.getEndTime());
        slot.setStatus(SlotStatus.AVAILABLE);
        slot.setManual(true);

        DoctorSlot savedSlot =
                doctorSlotRepository.save(slot);

        return mapToResponse(savedSlot);
    }

    // Get available slots for a doctor on a particular date
    public List<DoctorSlotResponse> getAvailableSlots(
            Long doctorId,
            LocalDate date) {

        if (!doctorRepository.existsById(doctorId)) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Doctor not found with ID: " + doctorId
            );
        }

        if (date == null || date.isBefore(LocalDate.now())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Please provide a valid current or future date"
            );
        }

        List<DoctorSlot> slots =
                doctorSlotRepository
                        .findByDoctor_IdAndSlotDateAndStatusOrderByStartTimeAsc(
                                doctorId,
                                date,
                                SlotStatus.AVAILABLE
                        );

        if (doctorRepository.findById(doctorId).orElseThrow().getApprovalStatus() != DoctorApprovalStatus.APPROVED) {
            return List.of();
        }
        return slots.stream()
                .filter(s -> date.isAfter(LocalDate.now()) || s.getStartTime().isAfter(java.time.LocalTime.now()))
                .map(this::mapToResponse)
                .toList();
    }

    // Remove a slot the doctor added by hand
    @Transactional
    public void deleteSlot(Long doctorId, Long slotId) {
        DoctorSlot slot = doctorSlotRepository.findByIdForUpdate(slotId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Slot not found"));
        if (!slot.getDoctor().getId().equals(doctorId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "This slot belongs to another doctor");
        }
        if (!slot.isManual()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Change the weekly schedule to remove this slot");
        }
        if (slot.getStatus() == SlotStatus.BOOKED) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "A booked slot cannot be removed");
        }
        if (appointmentRepository.existsByDoctorSlotId(slotId)) {
            slot.setManual(false);                  // has history: hide it instead of deleting
            slot.setStatus(SlotStatus.BLOCKED);
        } else {
            doctorSlotRepository.delete(slot);
        }
    }

    // Convert Entity into DTO
    private DoctorSlotResponse mapToResponse(
            DoctorSlot slot) {

        return new DoctorSlotResponse(
                slot.getId(),
                slot.getDoctor().getId(),
                slot.getSlotDate(),
                slot.getStartTime(),
                slot.getEndTime(),
                slot.getStatus(),
                slot.isManual()
        );
    }
}
