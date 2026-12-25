package com.smartcare.repository;

import com.smartcare.entity.Appointment;
import com.smartcare.enums.AppointmentStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface AppointmentRepository extends JpaRepository<Appointment, Long> {

    Optional<Appointment> findByAppointmentNumber(String appointmentNumber);

    List<Appointment> findByPatientId(Long patientId);

    List<Appointment> findByDoctorId(Long doctorId);

    List<Appointment> findByPatientIdAndStatus(
            Long patientId, AppointmentStatus status);

    List<Appointment> findByDoctorIdAndStatus(
            Long doctorId, AppointmentStatus status);

    boolean existsByDoctorSlotId(Long doctorSlotId);

}
