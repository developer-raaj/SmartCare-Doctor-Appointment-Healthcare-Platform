package com.smartcare.dto;

import com.smartcare.enums.DoctorApprovalStatus;

import java.math.BigDecimal;

public record DoctorResponse(
        Long id,
        Long userId,
        String name,
        String email,
        String mobile,
        Long specializationId,
        String specialization,
        String qualification,
        Integer experienceYears,
        BigDecimal consultationFee,
        String clinicName,
        String clinicAddress,
        String city,
        String registrationNumber,
        DoctorApprovalStatus approvalStatus
) {
}
