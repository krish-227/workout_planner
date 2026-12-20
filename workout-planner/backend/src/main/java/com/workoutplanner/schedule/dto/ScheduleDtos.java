package com.workoutplanner.schedule.dto;

import com.workoutplanner.schedule.enums.RecurrenceType;
import com.workoutplanner.schedule.enums.ScheduleStatus;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.UUID;

public final class ScheduleDtos {
    private ScheduleDtos() {
    }

    public record CreateScheduleRequest(
            Long workoutId,
            Long planDayId,
            @Size(max = 120) String title,
            @NotNull LocalDate scheduledDate,
            LocalTime scheduledTime,
            RecurrenceType recurrenceType,
            List<DayOfWeek> recurrenceDays,
            @Min(1) @Max(12) Integer weeksCount,
            @Size(max = 300) String notes
    ) {}

    public record UpdateScheduleStatusRequest(@NotNull ScheduleStatus status) {}

    public record ScheduleResponse(
            Long id,
            Long workoutId,
            Long planDayId,
            String title,
            LocalDate scheduledDate,
            LocalTime scheduledTime,
            RecurrenceType recurrenceType,
            String recurrenceDays,
            UUID recurrenceGroupId,
            ScheduleStatus status,
            String notes
    ) {}
}
