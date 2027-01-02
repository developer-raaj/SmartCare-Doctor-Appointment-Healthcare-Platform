package com.smartcare.serviceimpl;

import org.springframework.transaction.annotation.Transactional;
import com.smartcare.entity.Doctor;
import com.smartcare.entity.Specialization;
import com.smartcare.entity.User;
import com.smartcare.enums.DoctorApprovalStatus;
import com.smartcare.enums.Role;
import com.smartcare.exception.BusinessException;
import com.smartcare.exception.ResourceNotFoundException;
import com.smartcare.repository.DoctorRepository;
import com.smartcare.repository.SpecializationRepository;
import com.smartcare.repository.UserRepository;
import com.smartcare.service.DoctorService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class DoctorServiceImpl implements DoctorService {

    private final DoctorRepository doctorRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private SpecializationRepository specializationRepository;

    @Autowired
    private AccountRemovalService accountRemoval;

    // Constructor Injection
    public DoctorServiceImpl(DoctorRepository doctorRepository){
        this.doctorRepository = doctorRepository;
    }

    @Override
    public Doctor saveDoctor(Doctor doctor) {
        User user = userRepository.findById(doctor.getUser().getId())
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        Specialization specialization = specializationRepository.findById(doctor.getSpecialization().getId())
                .orElseThrow(() -> new ResourceNotFoundException("Specialization not found"));

        if (user.getRole() != Role.DOCTOR) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "User must have DOCTOR role"
            );
        }

        if (doctorRepository.existsByUserId(user.getId())) {
            throw new BusinessException(
                    "Doctor profile already exists for this user"
            );
        }

        doctor.setUser(user);
        doctor.setSpecialization(specialization);

        doctor.setApprovalStatus(DoctorApprovalStatus.PENDING);

        return doctorRepository.save(doctor);
    }

    @Override
    public Doctor getDoctorById(Long id) {
        return doctorRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Doctor Not Found With Id: "+ id));
    }

    @Override
    public List<Doctor> getAllDoctors() {
        return doctorRepository.findAll();
    }

    @Override
    public void deleteDoctor(Long id) {
        accountRemoval.removeDoctor(id);
    }

    @Override
    @Transactional
    public Doctor approveDoctor(Long doctorId) {

        Doctor doctor = doctorRepository.findById(doctorId)
                .orElseThrow(() -> new ResourceNotFoundException("Doctor not found"));

        doctor.setApprovalStatus(DoctorApprovalStatus.APPROVED);
        doctor.getUser().setEnabled(true);          // re-activates a removed doctor

        return doctorRepository.save(doctor);
    }

    @Override
    public Doctor rejectDoctor(Long doctorId) {
        Doctor doctor = doctorRepository.findById(doctorId)
                .orElseThrow(() -> new ResourceNotFoundException("Doctor not found"));

        doctor.setApprovalStatus(DoctorApprovalStatus.REJECTED);

        return doctorRepository.save(doctor);
    }
}
