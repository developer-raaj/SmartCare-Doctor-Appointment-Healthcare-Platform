package com.smartcare.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class RescheduleAppointmentRequest {

    @NotNull(message = "New doctor slot ID is required")
    @Positive(message = "Doctor slot ID must be positive")
    private Long newDoctorSlotId;
}
