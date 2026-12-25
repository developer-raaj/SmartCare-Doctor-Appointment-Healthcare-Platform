package com.smartcare.serviceimpl;

import com.smartcare.entity.Doctor;
import com.smartcare.repository.DoctorRepository;
import com.smartcare.service.DoctorService;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class DoctorServiceImpl implements DoctorService {

    private final DoctorRepository doctorRepository;

    // Constructor Injection
    public DoctorServiceImpl(DoctorRepository doctorRepository){
        this.doctorRepository = doctorRepository;
    }

    @Override
    public Doctor saveDoctor(Doctor doctor) {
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
}
