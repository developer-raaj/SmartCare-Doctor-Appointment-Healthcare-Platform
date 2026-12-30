package com.smartcare.serviceimpl;

import com.smartcare.dto.DoctorResponse;
import com.smartcare.dto.DoctorUpdateRequest;
import com.smartcare.entity.Doctor;
import com.smartcare.entity.Specialization;
import com.smartcare.entity.User;
import com.smartcare.enums.DoctorApprovalStatus;
import com.smartcare.exception.ResourceNotFoundException;
import com.smartcare.repository.DoctorRepository;
import com.smartcare.repository.SpecializationRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class DoctorProfileService {

    private final DoctorRepository doctorRepository;
    private final SpecializationRepository specializationRepository;

    // Admin sees all doctors, others see only approved doctors
    @Transactional(readOnly = true)
    public List<DoctorResponse> getAll() {
        List<Doctor> doctors = isAdmin()
                ? doctorRepository.findAll()
                : doctorRepository.findByApprovalStatus(DoctorApprovalStatus.APPROVED);

        return doctors.stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public Page<DoctorResponse> search(String name, Long specializationId, String city,
                                       BigDecimal maxFee, Integer minExperience,
                                       LocalDate date, String sortBy, int page, int size) {
        if (date != null && date.isBefore(LocalDate.now())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Available date cannot be in the past");
        }
        if (page < 0 || size < 1 || size > 100) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Page must be 0 or more and size must be 1 to 100");
        }

        Sort sort = switch (sortBy) {
            case "fee" -> Sort.by("consultationFee").ascending();
            case "experience" -> Sort.by("experienceYears").descending();
            default -> Sort.by("id").ascending();
        };

        return doctorRepository.search(
                        clean(name), specializationId, clean(city), maxFee, minExperience,
                        date, LocalDate.now(), LocalTime.now(),
                        PageRequest.of(page, size, sort))
                .map(this::toResponse);
    }

    private String clean(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    @Transactional(readOnly = true)
    public DoctorResponse get(Long id) {
        Doctor doctor = find(id);

        if (doctor.getApprovalStatus() != DoctorApprovalStatus.APPROVED
                && !isAdmin() && !isOwner(doctor)) {
            throw new ResourceNotFoundException("Doctor Not Found With Id: " + id);
        }

        return toResponse(doctor);
    }

    @Transactional(readOnly = true)
    public DoctorResponse getMyProfile() {
        Doctor doctor = doctorRepository.findByUserEmail(currentUser().getName())
                .orElseThrow(() -> new ResourceNotFoundException("Doctor profile not found"));

        return toResponse(doctor);
    }

    @Transactional
    public DoctorResponse update(Long id, DoctorUpdateRequest request) {
        Doctor doctor = find(id);

        Specialization specialization = specializationRepository
                .findById(request.getSpecializationId())
                .orElseThrow(() -> new ResourceNotFoundException("Specialization not found"));

        User user = doctor.getUser();
        user.setName(request.getName());
        user.setMobile(request.getMobile());

        doctor.setSpecialization(specialization);
        doctor.setQualification(request.getQualification());
        doctor.setExperienceYears(request.getExperienceYears());
        doctor.setConsultationFee(request.getConsultationFee());
        doctor.setClinicName(request.getClinicName());
        doctor.setClinicAddress(request.getClinicAddress());
        doctor.setCity(request.getCity());

        // Saved automatically when the transaction ends
        return toResponse(doctor);
    }

    private Doctor find(Long id) {
        return doctorRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Doctor Not Found With Id: " + id));
    }

    private Authentication currentUser() {
        return SecurityContextHolder.getContext().getAuthentication();
    }

    private boolean isAdmin() {
        return currentUser().getAuthorities().stream()
                .anyMatch(a -> "ROLE_ADMIN".equals(a.getAuthority()));
    }

    private boolean isOwner(Doctor doctor) {
        return doctor.getUser().getEmail().equals(currentUser().getName());
    }

    // Email and registration number are shown only to admin and the doctor
    private DoctorResponse toResponse(Doctor doctor) {
        User user = doctor.getUser();
        boolean showPrivate = isAdmin() || isOwner(doctor);

        return new DoctorResponse(
                doctor.getId(),
                user.getId(),
                user.getName(),
                showPrivate ? user.getEmail() : null,
                user.getMobile(),
                doctor.getSpecialization().getId(),
                doctor.getSpecialization().getName(),
                doctor.getQualification(),
                doctor.getExperienceYears(),
                doctor.getConsultationFee(),
                doctor.getClinicName(),
                doctor.getClinicAddress(),
                doctor.getCity(),
                showPrivate ? doctor.getRegistrationNumber() : null,
                doctor.getApprovalStatus());
    }
}
