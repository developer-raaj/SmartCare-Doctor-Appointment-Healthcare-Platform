package com.smartcare.controller;

import com.smartcare.entity.Patient;
import com.smartcare.service.PatientService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/patients")
public class PatientController {

    private final PatientService patientService;

    public PatientController(PatientService patientService) {
        this.patientService = patientService;
    }

    // Register Patient
    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping
    public Patient savePatient(@RequestBody Patient patient) {

        return patientService.savePatient(patient);
    }

    // Get All Patients
    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping
    public List<Patient> getAllPatients() {

        return patientService.getAllPatients();
    }

    // Get Patient By ID
    @PreAuthorize("hasAuthority('ROLE_PATIENT') or hasAuthority('ROLE_ADMIN')")
    @GetMapping("/{id}")
    public Patient getPatientById(@PathVariable Long id) {

        return patientService.getPatientById(id);
    }

    // Delete Patient
    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("/{id}")
    public String deletePatient(@PathVariable Long id) {

        patientService.deletePatient(id);

        return "Patient deleted successfully";
    }
}
