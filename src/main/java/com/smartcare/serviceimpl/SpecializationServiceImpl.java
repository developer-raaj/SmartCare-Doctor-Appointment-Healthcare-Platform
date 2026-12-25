package com.smartcare.serviceimpl;

import com.smartcare.entity.Specialization;
import com.smartcare.repository.SpecializationRepository;
import com.smartcare.service.SpecializationService;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class SpecializationServiceImpl implements SpecializationService {

    private final SpecializationRepository specializationRepository;

    // Constructor Injection
    public SpecializationServiceImpl(SpecializationRepository specializationRepository){
        this.specializationRepository = specializationRepository;
    }

    @Override
    public Specialization saveSpecialization(Specialization specialization) {
        return specializationRepository.save(specialization);
    }

    @Override
    public Specialization getSpecializationById(Long id) {
        return specializationRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Specialization Not Found With Id: "+ id));
    }

    @Override
    public List<Specialization> getAllSpecializations() {
        return specializationRepository.findAll();
    }

    @Override
    public void deleteSpecialization(Long id) {

        if(!specializationRepository.existsById(id)){
            throw new RuntimeException("Specialization Not Found With Id: "+ id);
        }
        specializationRepository.deleteById(id);
    }
}
