package com.smartcare.serviceimpl;

import com.smartcare.dto.SpecializationRequest;
import com.smartcare.entity.Specialization;
import com.smartcare.exception.BusinessException;
import com.smartcare.exception.ResourceNotFoundException;
import com.smartcare.repository.DoctorRepository;
import com.smartcare.repository.SpecializationRepository;
import com.smartcare.service.SpecializationService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class SpecializationServiceImpl implements SpecializationService {

    private final SpecializationRepository specializationRepository;
    private final DoctorRepository doctorRepository;

    @Override
    @Transactional
    public Specialization saveSpecialization(SpecializationRequest request) {
        String name = request.getName().trim();

        if (specializationRepository.existsByNameIgnoreCase(name)) {
            throw new BusinessException("Specialization already exists: " + name);
        }

        Specialization specialization = new Specialization();
        specialization.setName(name);
        specialization.setDescription(request.getDescription());

        return specializationRepository.save(specialization);
    }

    @Override
    @Transactional
    public Specialization updateSpecialization(Long id, SpecializationRequest request) {
        Specialization specialization = getSpecializationById(id);
        String name = request.getName().trim();

        if (specializationRepository.existsByNameIgnoreCaseAndIdNot(name, id)) {
            throw new BusinessException("Specialization already exists: " + name);
        }

        specialization.setName(name);
        specialization.setDescription(request.getDescription());

        return specializationRepository.save(specialization);
    }

    @Override
    public Specialization getSpecializationById(Long id) {
        return specializationRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Specialization Not Found With Id: " + id));
    }

    @Override
    public List<Specialization> getAllSpecializations() {
        return specializationRepository.findAll();
    }

    @Override
    @Transactional
    public void deleteSpecialization(Long id) {
        Specialization specialization = getSpecializationById(id);

        if (doctorRepository.existsBySpecializationId(id)) {
            throw new BusinessException(
                    "Cannot delete: doctors are using this specialization");
        }

        specializationRepository.delete(specialization);
    }
}
