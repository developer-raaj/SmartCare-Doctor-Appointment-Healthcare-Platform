package com.smartcare.dto;

import com.smartcare.enums.AppointmentStatus;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Getter
@Setter
public class AppointmentResponse {

    private Long id;

    private String appointmentNumber;

    private Long patientId;

    private String patientName;

    private Long doctorId;

    private String doctorName;

    // Doctor details
    private String specialization;
    private String clinicName;
    private String clinicAddress;
    private String city;
    private String doctorMobile;

    private java.time.LocalTime startTime;
    private java.time.LocalTime endTime;

    private Long doctorSlotId;

    private LocalDate appointmentDate;

    private BigDecimal consultationFee;

    private AppointmentStatus status;

    private String reason;

    private LocalDateTime createdAt;
}
