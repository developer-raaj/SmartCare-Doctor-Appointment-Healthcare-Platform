package com.smartcare.repository;

import com.smartcare.entity.Appointment;
import com.smartcare.enums.AppointmentStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public interface AppointmentRepository extends JpaRepository<Appointment, Long> {

    long countByAppointmentDate(LocalDate appointmentDate);

    long countByStatus(AppointmentStatus status);

    Optional<Appointment> findByAppointmentNumber(String appointmentNumber);

    List<Appointment> findByPatientId(Long patientId);

    List<Appointment> findByDoctorId(Long doctorId);

    List<Appointment> findByStatus(AppointmentStatus status);

    List<Appointment> findByAppointmentDate(LocalDate date);

    List<Appointment> findByPatientIdAndDoctorId(
            Long patientId, Long doctorId);

    List<Appointment> findByPatientIdAndStatus(
            Long patientId, AppointmentStatus status);

    List<Appointment> findByDoctorIdAndStatus(
            Long doctorId, AppointmentStatus status);

    List<Appointment> findByAppointmentDateAndStatus(
            LocalDate date, AppointmentStatus status);

    Optional<Appointment> findByDoctorSlotIdAndStatus(
            Long doctorSlotId,
            AppointmentStatus status
    );

    boolean existsByDoctorSlotId(Long doctorSlotId);

    List<Appointment> findByDoctorIdAndAppointmentDate(
            Long doctorId,
            LocalDate appointmentDate
    );

    List<Appointment> findByDoctorIdAndAppointmentDateAfter(
            Long doctorId,
            LocalDate appointmentDate
    );

    long countByDoctorIdAndStatus(Long doctorId, AppointmentStatus status);

    List<Appointment> findByPatientIdAndAppointmentDate(
            Long patientId,
            LocalDate appointmentDate
    );

    List<Appointment> findByPatientIdAndAppointmentDateAfter(
            Long patientId,
            LocalDate appointmentDate
    );

    long countByPatientIdAndStatus(Long patientId, AppointmentStatus status);

    boolean existsByDoctorSlotIdAndStatusIn(
            Long doctorSlotId,
            List<AppointmentStatus> statuses
    );

    @Query("""
    SELECT a FROM Appointment a
    WHERE (:patientId IS NULL OR a.patient.id = :patientId)
    AND (:doctorId IS NULL OR a.doctor.id = :doctorId)
    AND (:status IS NULL OR a.status = :status)
    AND (:date IS NULL OR a.appointmentDate = :date)
    """)
    Page<Appointment> searchAppointments(
            @Param("patientId") Long patientId,
            @Param("doctorId") Long doctorId,
            @Param("status") AppointmentStatus status,
            @Param("date") LocalDate date,
            Pageable pageable
    );

    // Lock appointment during status changes or rescheduling
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT a FROM Appointment a WHERE a.id = :appointmentId")
    Optional<Appointment> findByIdForUpdate(
            @Param("appointmentId") Long appointmentId
    );
}
