package com.smartcare.dto;

import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;
import java.time.LocalTime;

@Getter
@Setter
public class DoctorSlotRequest {

    private LocalDate slotDate;

    private LocalTime startTime;

    private LocalTime endTime;

}
