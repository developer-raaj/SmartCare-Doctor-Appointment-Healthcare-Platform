package com.smartcare.service;

import com.smartcare.entity.Doctor;

import java.util.List;

public interface DoctorService {

    Doctor saveDoctor(Doctor doctor);

    Doctor getDoctorById(Long id);

    List<Doctor> getAllDoctors();

    void deleteDoctor(Long id);

    Doctor approveDoctor(Long doctorId);

    Doctor rejectDoctor(Long doctorId);
}
