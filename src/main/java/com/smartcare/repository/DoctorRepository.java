package com.smartcare.repository;

import com.smartcare.entity.Doctor;
import com.smartcare.entity.Patient;
import com.smartcare.enums.DoctorApprovalStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface DoctorRepository extends JpaRepository<Doctor, Long> {

    boolean existsByUserId(Long userId);

    long countByApprovalStatus(DoctorApprovalStatus approvalStatus);

    // Search approved doctors, every filter is optional
    @org.springframework.data.jpa.repository.Query("""
        SELECT d FROM Doctor d
        WHERE d.approvalStatus = com.smartcare.enums.DoctorApprovalStatus.APPROVED
        AND (:name IS NULL OR LOWER(d.user.name) LIKE LOWER(CONCAT('%', :name, '%')))
        AND (:specializationId IS NULL OR d.specialization.id = :specializationId)
        AND (:city IS NULL OR LOWER(d.city) = LOWER(:city))
        AND (:maxFee IS NULL OR d.consultationFee <= :maxFee)
        AND (:minExperience IS NULL OR d.experienceYears >= :minExperience)
        AND (:date IS NULL OR EXISTS (
            SELECT s.id FROM DoctorSlot s
            WHERE s.doctor = d
            AND s.slotDate = :date
            AND s.status = com.smartcare.enums.SlotStatus.AVAILABLE
            AND (s.slotDate > :today OR s.startTime > :now)
        ))
    """)
    org.springframework.data.domain.Page<Doctor> search(
            @org.springframework.data.repository.query.Param("name") String name,
            @org.springframework.data.repository.query.Param("specializationId") Long specializationId,
            @org.springframework.data.repository.query.Param("city") String city,
            @org.springframework.data.repository.query.Param("maxFee") java.math.BigDecimal maxFee,
            @org.springframework.data.repository.query.Param("minExperience") Integer minExperience,
            @org.springframework.data.repository.query.Param("date") java.time.LocalDate date,
            @org.springframework.data.repository.query.Param("today") java.time.LocalDate today,
            @org.springframework.data.repository.query.Param("now") java.time.LocalTime now,
            org.springframework.data.domain.Pageable pageable);

    boolean existsBySpecializationId(Long specializationId);

    List<Doctor> findByApprovalStatus(DoctorApprovalStatus approvalStatus);

    boolean existsByRegistrationNumber(String registrationNumber);

    Optional<Doctor> findByUserEmail(String email);
}
