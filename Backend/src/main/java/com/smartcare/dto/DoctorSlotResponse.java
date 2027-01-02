package com.smartcare.dto;

import com.smartcare.enums.SlotStatus;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.time.LocalDate;
import java.time.LocalTime;

@Getter
@AllArgsConstructor
public class DoctorSlotResponse {

    private Long slotId;

    private Long doctorId;

    private LocalDate slotDate;

    private LocalTime startTime;

    private LocalTime endTime;

    private SlotStatus status;

    private boolean manual;

}
