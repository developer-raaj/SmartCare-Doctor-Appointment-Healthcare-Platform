package com.smartcare.repository;

import com.smartcare.entity.DoctorAvailability;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface DoctorAvailabilityRepository extends JpaRepository<DoctorAvailability, Long> {

    List<DoctorAvailability> findByDoctorId(Long doctorId);

    // Runs immediately, so the new week can be inserted afterwards
    @Modifying(flushAutomatically = true)
    @Query("DELETE FROM DoctorAvailability a WHERE a.doctor.id = :doctorId")
    void deleteWeek(@Param("doctorId") Long doctorId);
}
