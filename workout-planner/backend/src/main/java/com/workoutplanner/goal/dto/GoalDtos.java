package com.workoutplanner.goal.dto;

import com.workoutplanner.common.enums.GoalType;
import com.workoutplanner.goal.enums.GoalStatus;
import com.workoutplanner.goal.enums.GoalUnit;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

public final class GoalDtos {
    private GoalDtos() {
    }

    public record CreateGoalRequest(
            @NotNull GoalType goalType,
            @NotBlank @Size(max = 140) String title,
            Long targetExerciseId,
            @NotNull BigDecimal startValue,
            BigDecimal currentValue,
            @NotNull BigDecimal targetValue,
            @NotNull GoalUnit unit,
            LocalDate startDate,
            LocalDate targetDate
    ) {}

    public record UpdateGoalRequest(
            @Size(max = 140) String title,
            BigDecimal targetValue,
            BigDecimal currentValue,
            LocalDate targetDate,
            GoalStatus status
    ) {}

    public record UpdateGoalProgressRequest(@NotNull BigDecimal currentValue) {}

    public record GoalResponse(
            Long id,
            GoalType goalType,
            String title,
            Long targetExerciseId,
            String targetExerciseName,
            BigDecimal startValue,
            BigDecimal currentValue,
            BigDecimal targetValue,
            GoalUnit unit,
            double progressPercent,
            LocalDate startDate,
            LocalDate targetDate,
            GoalStatus status,
            Instant achievedAt
    ) {}
}
