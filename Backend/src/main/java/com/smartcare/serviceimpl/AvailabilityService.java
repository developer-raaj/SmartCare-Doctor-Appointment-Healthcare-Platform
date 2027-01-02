package com.smartcare.serviceimpl;

import com.smartcare.dto.WeeklyAvailability;
import com.smartcare.entity.Doctor;
import com.smartcare.entity.DoctorAvailability;
import com.smartcare.entity.DoctorSlot;
import com.smartcare.enums.DoctorApprovalStatus;
import com.smartcare.enums.SlotStatus;
import com.smartcare.exception.ResourceNotFoundException;
import com.smartcare.repository.AppointmentRepository;
import com.smartcare.repository.DoctorAvailabilityRepository;
import com.smartcare.repository.DoctorRepository;
import com.smartcare.repository.DoctorSlotRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.*;
import java.util.*;

@Service
@RequiredArgsConstructor
public class AvailabilityService {

    // Slots are kept ready for this many days, including today
    private static final int DAYS_AHEAD = 30;

    private final DoctorAvailabilityRepository availabilityRepository;
    private final DoctorRepository doctorRepository;
    private final DoctorSlotRepository slotRepository;
    private final AppointmentRepository appointmentRepository;

    @Transactional(readOnly = true)
    public WeeklyAvailability get(Long doctorId) {
        findDoctor(doctorId);
        List<DoctorAvailability> week = availabilityRepository.findByDoctorId(doctorId);

        List<WeeklyAvailability.Day> days = week.stream()
                .sorted(Comparator.comparing(DoctorAvailability::getDayOfWeek))
                .map(a -> new WeeklyAvailability.Day(
                        a.getDayOfWeek(), a.getStartTime(), a.getEndTime()))
                .toList();

        Integer duration = week.isEmpty() ? null : week.get(0).getSlotMinutes();
        return new WeeklyAvailability(duration, days);
    }

    @Transactional
    public WeeklyAvailability save(Long doctorId, WeeklyAvailability request) {
        Doctor doctor = findDoctor(doctorId);

        if (doctor.getApprovalStatus() != DoctorApprovalStatus.APPROVED) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "Only approved doctors can set availability");
        }
        validate(request);

        availabilityRepository.deleteWeek(doctorId);

        List<DoctorAvailability> week = new ArrayList<>();
        for (WeeklyAvailability.Day day : request.days()) {
            DoctorAvailability availability = new DoctorAvailability();
            availability.setDoctor(doctor);
            availability.setDayOfWeek(day.dayOfWeek());
            availability.setStartTime(day.startTime());
            availability.setEndTime(day.endTime());
            availability.setSlotMinutes(request.appointmentDuration());
            week.add(availability);
        }
        availabilityRepository.saveAll(week);

        applySchedule(doctor, week, true);

        return get(doctorId);
    }

    // Adds slots for new dates. Runs after startup and then every 6 hours.
    @Scheduled(initialDelay = 10_000, fixedDelay = 6 * 60 * 60 * 1000)
    @Transactional
    public void generateUpcomingSlots() {
        for (Doctor doctor : doctorRepository.findByApprovalStatus(DoctorApprovalStatus.APPROVED)) {
            applySchedule(doctor, availabilityRepository.findByDoctorId(doctor.getId()), false);
        }
    }

    // replace = true: the doctor changed the schedule, so old free slots are removed
    private void applySchedule(Doctor doctor, List<DoctorAvailability> week, boolean replace) {
        if (week.isEmpty() && !replace) {
            return;
        }

        LocalDate today = LocalDate.now();
        LocalTime now = LocalTime.now();
        LocalDate lastDay = today.plusDays(DAYS_AHEAD - 1);

        Map<LocalDate, List<DoctorSlot>> existing = new HashMap<>();
        for (DoctorSlot slot : slotRepository.findForScheduleUpdate(doctor.getId(), today, lastDay)) {
            existing.computeIfAbsent(slot.getSlotDate(), d -> new ArrayList<>()).add(slot);
        }

        List<DoctorSlot> toSave = new ArrayList<>();

        for (LocalDate date = today; !date.isAfter(lastDay); date = date.plusDays(1)) {
            Map<LocalTime, LocalTime> wanted = slotTimes(week, date);
            if (date.equals(today)) {
                wanted.keySet().removeIf(start -> !start.isAfter(now));
            }

            List<DoctorSlot> slots = existing.getOrDefault(date, List.of());
            List<DoctorSlot> kept = new ArrayList<>();

            if (replace) {
                List<DoctorSlot> booked = slots.stream()
                        .filter(s -> s.getStatus() == SlotStatus.BOOKED || s.isManual())
                        .toList();
                kept.addAll(booked);

                for (DoctorSlot slot : slots) {
                    boolean past = date.equals(today) && !slot.getStartTime().isAfter(now);
                    if (slot.getStatus() == SlotStatus.BOOKED || slot.isManual() || past) {
                        continue;
                    }
                    LocalTime end = wanted.get(slot.getStartTime());

                    if (end != null && !overlaps(booked, slot.getStartTime(), end)) {
                        slot.setEndTime(end);
                        slot.setStatus(SlotStatus.AVAILABLE);
                        wanted.remove(slot.getStartTime());
                        kept.add(slot);
                    } else if (appointmentRepository.existsByDoctorSlotId(slot.getId())) {
                        // Has appointment history, so it cannot be deleted
                        slot.setStatus(SlotStatus.BLOCKED);
                    } else {
                        slotRepository.delete(slot);
                    }
                }
            } else {
                kept.addAll(slots);
            }

            for (Map.Entry<LocalTime, LocalTime> time : wanted.entrySet()) {
                if (!overlaps(kept, time.getKey(), time.getValue())) {
                    DoctorSlot slot = new DoctorSlot();
                    slot.setDoctor(doctor);
                    slot.setSlotDate(date);
                    slot.setStartTime(time.getKey());
                    slot.setEndTime(time.getValue());
                    slot.setStatus(SlotStatus.AVAILABLE);
                    toSave.add(slot);
                }
            }
        }

        slotRepository.saveAll(toSave);
    }

    // Start and end of every slot the weekly schedule gives for this date
    private Map<LocalTime, LocalTime> slotTimes(List<DoctorAvailability> week, LocalDate date) {
        Map<LocalTime, LocalTime> times = new TreeMap<>();

        for (DoctorAvailability day : week) {
            if (day.getDayOfWeek() != date.getDayOfWeek()) {
                continue;
            }
            LocalTime start = day.getStartTime();
            while (Duration.between(start, day.getEndTime()).toMinutes() >= day.getSlotMinutes()) {
                LocalTime end = start.plusMinutes(day.getSlotMinutes());
                times.put(start, end);
                start = end;
            }
        }
        return times;
    }

    private boolean overlaps(List<DoctorSlot> slots, LocalTime start, LocalTime end) {
        return slots.stream().anyMatch(s ->
                s.getStartTime().isBefore(end) && s.getEndTime().isAfter(start));
    }

    private void validate(WeeklyAvailability request) {
        Set<DayOfWeek> seen = new HashSet<>();

        for (WeeklyAvailability.Day day : request.days()) {
            if (!seen.add(day.dayOfWeek())) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "Day is repeated: " + day.dayOfWeek());
            }
            if (!day.endTime().isAfter(day.startTime())) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "End time must be after start time: " + day.dayOfWeek());
            }
        }
    }

    private Doctor findDoctor(Long doctorId) {
        return doctorRepository.findById(doctorId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Doctor Not Found With Id: " + doctorId));
    }
}
