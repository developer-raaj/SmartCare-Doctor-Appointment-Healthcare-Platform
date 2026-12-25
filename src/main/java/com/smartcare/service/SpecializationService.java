package com.smartcare.service;

import com.smartcare.entity.Specialization;

import java.util.List;

public interface SpecializationService {

    Specialization saveSpecialization(Specialization specialization);

    Specialization getSpecializationById(Long id);

    List<Specialization> getAllSpecializations();

    void deleteSpecialization(Long id);
}
