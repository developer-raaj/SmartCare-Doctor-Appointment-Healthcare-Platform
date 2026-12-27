package com.smartcare.controller;

import com.smartcare.entity.Doctor;
import com.smartcare.service.DoctorService;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/doctors")
public class DoctorController {

    private final DoctorService doctorService;

    public DoctorController(DoctorService doctorService) {
        this.doctorService = doctorService;
    }

    // Register Doctor
    @PostMapping
    public Doctor saveDoctor(@RequestBody Doctor doctor) {

        return doctorService.saveDoctor(doctor);
    }

    // Get All Doctors
    @GetMapping
    public List<Doctor> getAllDoctors() {

        return doctorService.getAllDoctors();
    }

    // Get Doctor By ID
    @GetMapping("/{id}")
    public Doctor getDoctorById(@PathVariable Long id) {

        return doctorService.getDoctorById(id);
    }

    // Delete Doctor
    @DeleteMapping("/{id}")
    public String deleteDoctor(@PathVariable Long id) {

        doctorService.deleteDoctor(id);

        return "Doctor deleted successfully";
    }

    // Approve Doctor
    @PutMapping("/{doctorId}/approve")
    public Doctor approveDoctor(@PathVariable Long doctorId) {
        return doctorService.approveDoctor(doctorId);
    }
}
