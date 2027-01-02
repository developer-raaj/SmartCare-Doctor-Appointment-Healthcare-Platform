package com.smartcare.service;

import com.smartcare.dto.PatientProfileResponse;
import com.smartcare.entity.Patient;

import java.util.List;

public interface PatientService {

    Patient savePatient(Patient patient);

    Patient getPatientById(Long id);

    List<Patient> getAllPatients();

    void deletePatient(Long id);

    PatientProfileResponse getMyProfile(String email);
}
