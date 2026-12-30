package com.smartcare.dto;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class DoctorAppointmentCountResponse {
    private long pending;
    private long confirmed;
    private long completed;
    private long cancelled;
    private long rejected;
    private long total;
}
