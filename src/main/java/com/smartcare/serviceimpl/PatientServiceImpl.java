package com.smartcare.serviceimpl;

import com.smartcare.entity.Patient;
import com.smartcare.entity.User;
import com.smartcare.enums.Role;
import com.smartcare.repository.PatientRepository;
import com.smartcare.repository.UserRepository;
import com.smartcare.service.PatientService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class PatientServiceImpl implements PatientService {

    private final PatientRepository patientRepository;
    private final UserRepository userRepository;

    // Constructor Injection
    public PatientServiceImpl(PatientRepository patientRepository, UserRepository userRepository){
        this.patientRepository = patientRepository;
        this.userRepository = userRepository;
    }

    @Override
    @Transactional
    public Patient savePatient(Patient patient) {
        // 1. Get the User associated with Patient
        User user = patient.getUser();

        if (user == null) {
            throw new RuntimeException("Patient user details are required");
        }

        // 2. Ensure correct role
        user.setRole(Role.PATIENT);

        // 3. Save User first
        User savedUser = userRepository.save(user);

        // 4. Set saved User inside Patient
        patient.setUser(savedUser);

        // 5. Save Patient
        return patientRepository.save(patient);
    }

    @Override
    public Patient getPatientById(Long id) {
        return patientRepository.findPatientWithUserById(id)
                .orElseThrow(() -> new RuntimeException("Patient Not Found With Id: "+ id));
    }

    @Override
    public List<Patient> getAllPatients() {
        return patientRepository.findAll();
    }

    @Override
    public void deletePatient(Long id) {
        if(!patientRepository.existsById(id)){
            throw new RuntimeException("Patient Not Found With Id: "+ id);
        }
        patientRepository.deleteById(id);

    }
}
