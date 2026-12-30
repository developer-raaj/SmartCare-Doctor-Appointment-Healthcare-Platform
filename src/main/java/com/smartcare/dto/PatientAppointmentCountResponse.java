package com.smartcare.dto;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class PatientAppointmentCountResponse {
    private long pending;
    private long confirmed;
    private long completed;
    private long cancelled;
    private long rejected;
    private long total;
}
