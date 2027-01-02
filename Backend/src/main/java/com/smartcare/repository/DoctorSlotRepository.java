package com.smartcare.repository;

import com.smartcare.entity.DoctorSlot;
import com.smartcare.enums.SlotStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

public interface DoctorSlotRepository extends JpaRepository<DoctorSlot, Long> {

    // Find available slots for a particular doctor and date
    List<DoctorSlot> findByDoctor_IdAndSlotDateAndStatusOrderByStartTimeAsc(
            Long doctorId,
            LocalDate slotDate,
            SlotStatus status
    );

    List<DoctorSlot> findByDoctor_Id(Long doctorId);

    // Find all slots between two dates
    List<DoctorSlot> findByDoctor_IdAndSlotDateBetweenOrderBySlotDateAscStartTimeAsc(
            Long doctorId,
            LocalDate startDate,
            LocalDate endDate
    );

    // Check duplicate starting time
    boolean existsByDoctor_IdAndSlotDateAndStartTime(
            Long doctorId,
            LocalDate slotDate,
            LocalTime startTime
    );

    // Check overlapping slots
    @Query("""
        SELECT COUNT(s) > 0
        FROM DoctorSlot s
        WHERE s.doctor.id = :doctorId
        AND s.slotDate = :slotDate
        AND s.startTime < :endTime
        AND s.endTime > :startTime
    """)
    boolean existsOverlappingSlot(
            @Param("doctorId") Long doctorId,
            @Param("slotDate") LocalDate slotDate,
            @Param("startTime") LocalTime startTime,
            @Param("endTime") LocalTime endTime
    );

    // Lock a doctor's slots while the schedule is being applied
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        SELECT s FROM DoctorSlot s
        WHERE s.doctor.id = :doctorId
        AND s.slotDate BETWEEN :from AND :to
    """)
    List<DoctorSlot> findForScheduleUpdate(
            @Param("doctorId") Long doctorId,
            @Param("from") LocalDate from,
            @Param("to") LocalDate to
    );

    // Lock doctor slot during appointment booking
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT s FROM DoctorSlot s WHERE s.id = :slotId")
    Optional<DoctorSlot> findByIdForUpdate(
            @Param("slotId") Long slotId
    );
}
