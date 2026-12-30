package com.smartcare.service;

import com.smartcare.dto.SpecializationRequest;
import com.smartcare.entity.Specialization;

import java.util.List;

public interface SpecializationService {

    Specialization saveSpecialization(SpecializationRequest request);

    Specialization updateSpecialization(Long id, SpecializationRequest request);

    Specialization getSpecializationById(Long id);

    List<Specialization> getAllSpecializations();

    void deleteSpecialization(Long id);
}
