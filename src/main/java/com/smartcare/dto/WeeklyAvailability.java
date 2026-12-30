package com.smartcare.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.List;

// Used for both request and response. A day that is not listed is a holiday.
public record WeeklyAvailability(
        @NotNull(message = "Appointment duration is required")
        @Min(value = 5, message = "Duration must be at least 5 minutes")
        @Max(value = 120, message = "Duration cannot exceed 120 minutes")
        Integer appointmentDuration,

        @NotNull(message = "Days are required")
        List<@Valid @NotNull Day> days) {

    public record Day(
            @NotNull(message = "Day is required") DayOfWeek dayOfWeek,
            @NotNull(message = "Start time is required") LocalTime startTime,
            @NotNull(message = "End time is required") LocalTime endTime) {
    }
}