package com.smartcare.repository;

import com.smartcare.entity.Doctor;
import com.smartcare.entity.Patient;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface DoctorRepository extends JpaRepository<Doctor, Long> {

    boolean existsByUserId(Long userId);

    Optional<Doctor> findByUserEmail(String email);
}
