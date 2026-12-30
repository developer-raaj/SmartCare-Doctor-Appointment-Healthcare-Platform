package com.smartcare.serviceimpl;

import com.smartcare.dto.DoctorRegisterRequest;
import com.smartcare.dto.PatientRegisterRequest;
import com.smartcare.dto.RegisterResponse;
import com.smartcare.entity.Doctor;
import com.smartcare.entity.Patient;
import com.smartcare.entity.Specialization;
import com.smartcare.entity.User;
import com.smartcare.enums.DoctorApprovalStatus;
import com.smartcare.enums.Role;
import com.smartcare.exception.BusinessException;
import com.smartcare.exception.ResourceNotFoundException;
import com.smartcare.repository.DoctorRepository;
import com.smartcare.repository.PatientRepository;
import com.smartcare.repository.SpecializationRepository;
import com.smartcare.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class RegistrationService {

    private final UserRepository userRepository;
    private final PatientRepository patientRepository;
    private final DoctorRepository doctorRepository;
    private final SpecializationRepository specializationRepository;
    private final PasswordEncoder passwordEncoder;

    @Transactional
    public RegisterResponse registerPatient(PatientRegisterRequest request) {
        User user = createUser(request.getName(), request.getEmail(),
                request.getPassword(), request.getMobile(), Role.PATIENT);

        Patient patient = new Patient();
        patient.setUser(user);
        patient.setGender(request.getGender());
        patient.setDateOfBirth(request.getDateOfBirth());
        patient.setAddress(request.getAddress());
        patient.setCity(request.getCity());
        patient = patientRepository.save(patient);

        return response(user, patient.getId(), "Patient registered successfully");
    }

    @Transactional
    public RegisterResponse registerDoctor(DoctorRegisterRequest request) {
        Specialization specialization = specializationRepository
                .findById(request.getSpecializationId())
                .orElseThrow(() -> new ResourceNotFoundException("Specialization not found"));

        if (doctorRepository.existsByRegistrationNumber(request.getRegistrationNumber())) {
            throw new BusinessException("Registration number already exists");
        }

        User user = createUser(request.getName(), request.getEmail(),
                request.getPassword(), request.getMobile(), Role.DOCTOR);

        Doctor doctor = new Doctor();
        doctor.setUser(user);
        doctor.setSpecialization(specialization);
        doctor.setQualification(request.getQualification());
        doctor.setExperienceYears(request.getExperienceYears());
        doctor.setConsultationFee(request.getConsultationFee());
        doctor.setClinicName(request.getClinicName());
        doctor.setClinicAddress(request.getClinicAddress());
        doctor.setCity(request.getCity());
        doctor.setRegistrationNumber(request.getRegistrationNumber());
        doctor.setApprovalStatus(DoctorApprovalStatus.PENDING);
        doctor = doctorRepository.save(doctor);

        return response(user, doctor.getId(),
                "Registration received. Waiting for admin approval");
    }

    private User createUser(String name, String email, String password,
                            String mobile, Role role) {
        if (userRepository.existsByEmail(email)) {
            throw new BusinessException("Email already exists: " + email);
        }
        User user = new User();
        user.setName(name);
        user.setEmail(email);
        user.setPassword(passwordEncoder.encode(password));
        user.setMobile(mobile);
        user.setRole(role);
        return userRepository.save(user);
    }

    private RegisterResponse response(User user, Long profileId, String message) {
        return new RegisterResponse(user.getId(), profileId, user.getName(),
                user.getEmail(), user.getRole(), message);
    }
}
