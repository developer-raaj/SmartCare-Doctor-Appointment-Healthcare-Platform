package com.smartcare.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Schema(description = "Request object for booking a doctor appointment")
public class AppointmentRequest {

    @Schema(
            description = "Unique patient profile ID",
            example = "1",
            requiredMode = Schema.RequiredMode.REQUIRED
    )
    @NotNull(message = "Patient ID is required")
    @Positive(message = "Patient ID must be positive")
    private Long patientId;

    @Schema(
            description = "Unique doctor profile ID",
            example = "1",
            requiredMode = Schema.RequiredMode.REQUIRED
    )
    @NotNull(message = "Doctor ID is required")
    @Positive(message = "Doctor ID must be positive")
    private Long doctorId;

    @Schema(
            description = "ID of the available doctor appointment slot",
            example = "1",
            requiredMode = Schema.RequiredMode.REQUIRED
    )
    @NotNull(message = "Doctor slot ID is required")
    @Positive(message = "Doctor slot ID must be positive")
    private Long doctorSlotId;

    @Schema(
            description = "Reason for booking the appointment",
            example = "General health checkup",
            requiredMode = Schema.RequiredMode.REQUIRED
    )
    @NotBlank(message = "Appointment reason is required")
    @Size(max = 500, message = "Appointment reason cannot exceed 500 characters")
    private String reason;

}
