package com.smartcare.repository;

import com.smartcare.entity.Patient;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface PatientRepository extends JpaRepository<Patient, Long> {

    @Query("SELECT p FROM Patient p JOIN FETCH p.user WHERE p.id = :id")
    Optional<Patient> findPatientWithUserById(@Param("id") Long id);

    Optional<Patient> findByUserEmail(String email);

    @Override
    @org.springframework.data.jpa.repository.EntityGraph(attributePaths = "user")
    java.util.List<Patient> findAll();
}
