package com.smartcare.dto;

import jakarta.validation.constraints.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

@Getter
@Setter
public class DoctorUpdateRequest {
    @NotBlank(message = "Name is required")
    @Size(max = 100)
    private String name;

    @NotBlank(message = "Mobile number is required")
    @Pattern(regexp = "\\d{10}", message = "Mobile number must be 10 digits")
    private String mobile;

    @NotNull(message = "Specialization ID is required")
    private Long specializationId;

    @NotBlank(message = "Qualification is required")
    @Size(max = 100)
    private String qualification;

    @NotNull(message = "Experience is required")
    @Min(0)
    @Max(70)
    private Integer experienceYears;

    @NotNull(message = "Consultation fee is required")
    @PositiveOrZero
    @Digits(integer = 8, fraction = 2)
    private BigDecimal consultationFee;

    @NotBlank(message = "Clinic name is required")
    @Size(max = 150)
    private String clinicName;

    @NotBlank(message = "Clinic address is required")
    @Size(max = 255)
    private String clinicAddress;

    @NotBlank(message = "City is required")
    @Size(max = 100)
    private String city;
}
