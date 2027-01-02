package com.smartcare.dto;

import com.smartcare.enums.Gender;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;

@Getter
@Setter
public class PatientProfileResponse {

    private Long patientId;

    private Long userId;

    private String name;

    private String email;

    private String mobile;

    private Gender gender;

    private LocalDate dateOfBirth;

    private String address;

    private String city;
}
