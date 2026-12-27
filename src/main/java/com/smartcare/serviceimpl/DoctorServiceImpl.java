package com.smartcare.serviceimpl;

import com.smartcare.entity.Doctor;
import com.smartcare.entity.Specialization;
import com.smartcare.entity.User;
import com.smartcare.enums.DoctorApprovalStatus;
import com.smartcare.repository.DoctorRepository;
import com.smartcare.repository.SpecializationRepository;
import com.smartcare.repository.UserRepository;
import com.smartcare.service.DoctorService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class DoctorServiceImpl implements DoctorService {

    private final DoctorRepository doctorRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private SpecializationRepository specializationRepository;

    // Constructor Injection
    public DoctorServiceImpl(DoctorRepository doctorRepository){
        this.doctorRepository = doctorRepository;
    }

    @Override
    public Doctor saveDoctor(Doctor doctor) {
        User user = userRepository.findById(5L)
                .orElseThrow(() -> new RuntimeException("User not found"));

        Specialization specialization = specializationRepository.findById(1L)
                .orElseThrow(() -> new RuntimeException("Specialization not found"));

        doctor.setUser(user);
        doctor.setSpecialization(specialization);

        return doctorRepository.save(doctor);
    }

    @Override
    public Doctor getDoctorById(Long id) {
        return doctorRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Doctor Not Found With Id: "+ id));
    }

    @Override
    public List<Doctor> getAllDoctors() {
        return doctorRepository.findAll();
    }

    @Override
    public void deleteDoctor(Long id) {

        if(!doctorRepository.existsById(id)){
            throw new RuntimeException("Doctor Not Found With Id: "+id);
        }
        doctorRepository.deleteById(id);
    }

    @Override
    public Doctor approveDoctor(Long doctorId) {

        Doctor doctor = doctorRepository.findById(doctorId)
                .orElseThrow(() -> new RuntimeException("Doctor not found"));

        doctor.setApprovalStatus(DoctorApprovalStatus.APPROVED);

        return doctorRepository.save(doctor);
    }
}
