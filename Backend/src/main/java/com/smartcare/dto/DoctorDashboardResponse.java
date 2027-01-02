package com.smartcare.dto;

import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

@Getter
@Setter
public class DoctorDashboardResponse {
    private long totalAppointments;
    private long todayAppointments;
    private long upcomingAppointments;
    private long pendingAppointments;
    private long confirmedAppointments;
    private long completedAppointments;
    private long cancelledAppointments;
    private long rejectedAppointments;
    private BigDecimal consultationFee;
    private WeeklyAvailability weeklyAvailability;
}
