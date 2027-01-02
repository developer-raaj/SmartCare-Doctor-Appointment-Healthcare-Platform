package com.smartcare.service;

import com.smartcare.dto.DoctorSlotRequest;
import com.smartcare.dto.DoctorSlotResponse;

import java.time.LocalDate;
import java.util.List;

public interface DoctorSlotService {

    DoctorSlotResponse createSlot(Long doctorId, DoctorSlotRequest request);

    List<DoctorSlotResponse> getAvailableSlots(Long doctorId, LocalDate date);

    void deleteSlot(Long doctorId, Long slotId);
}
