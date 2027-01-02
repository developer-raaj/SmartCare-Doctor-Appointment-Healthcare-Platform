package com.smartcare.dto;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class PatientDashboardResponse {
    private long totalAppointments;
    private long todayAppointments;
    private long upcomingAppointments;
    private long pastAppointments;

    private long pendingAppointments;
    private long confirmedAppointments;
    private long completedAppointments;
    private long cancelledAppointments;
    private long rejectedAppointments;
}
