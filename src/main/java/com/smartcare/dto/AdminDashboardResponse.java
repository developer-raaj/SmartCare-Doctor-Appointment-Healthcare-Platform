package com.smartcare.dto;

public record AdminDashboardResponse(
        long totalDoctors,
        long totalPatients,
        long pendingDoctorApprovals,
        long approvedDoctors,
        long totalAppointments,
        long todayAppointments,
        long cancelledAppointments,
        long totalSpecializations
) {
}
