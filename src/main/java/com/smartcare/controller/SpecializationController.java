package com.smartcare.controller;

import com.smartcare.entity.Specialization;
import com.smartcare.service.SpecializationService;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/specializations")
public class SpecializationController {

    private final SpecializationService specializationService;

    public SpecializationController(
            SpecializationService specializationService) {
        this.specializationService = specializationService;
    }

    // Save Specialization
    @PostMapping
    public Specialization saveSpecialization(
            @RequestBody Specialization specialization) {

        return specializationService.saveSpecialization(specialization);
    }

    // Get All Specializations
    @GetMapping
    public List<Specialization> getAllSpecializations() {

        return specializationService.getAllSpecializations();
    }

    // Get Specialization By ID
    @GetMapping("/{id}")
    public Specialization getSpecializationById(
            @PathVariable Long id) {

        return specializationService.getSpecializationById(id);
    }

    // Delete Specialization
    @DeleteMapping("/{id}")
    public String deleteSpecialization(@PathVariable Long id) {

        specializationService.deleteSpecialization(id);

        return "Specialization deleted successfully";
    }
}
