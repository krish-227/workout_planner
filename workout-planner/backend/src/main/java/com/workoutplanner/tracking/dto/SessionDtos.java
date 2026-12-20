package com.workoutplanner.tracking.dto;

import com.workoutplanner.exercise.enums.MuscleGroup;
import com.workoutplanner.exercise.enums.TrackingType;
import com.workoutplanner.tracking.enums.SessionStatus;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public final class SessionDtos {
    private SessionDtos() {
    }

    public record StartSessionRequest(
            Long workoutId,
            Long planDayId,
            Long scheduledWorkoutId,
            @Size(max = 120) String title
    ) {}

    public record AddSessionExerciseRequest(
            @NotNull Long exerciseId,
            @Size(max = 300) String notes
    ) {}

    public record LogSetRequest(
            @Min(1) Integer setNumber,
            @Min(0) @Max(1000) Integer repsCompleted,
            BigDecimal weightKg,
            @Min(0) @Max(86400) Integer durationSeconds,
            BigDecimal distanceMeters,
            @Min(0) @Max(3600) Integer restSecondsTaken,
            Boolean warmup,
            Boolean completed
    ) {}

    public record CompleteSessionRequest(
            @Min(1) @Max(5) Integer feelingRating,
            String notes,
            Integer durationSecondsOverride
    ) {}

    public record ExerciseSetResponse(
            Long id,
            Integer setNumber,
            Integer repsCompleted,
            BigDecimal weightKg,
            Integer durationSeconds,
            BigDecimal distanceMeters,
            Integer restSecondsTaken,
            boolean warmup,
            boolean completed
    ) {}

    public record SessionExerciseResponse(
            Long id,
            Long exerciseId,
            String exerciseName,
            MuscleGroup primaryMuscle,
            TrackingType trackingType,
            Integer orderIndex,
            String notes,
            List<ExerciseSetResponse> sets
    ) {}

    public record SessionSummaryResponse(
            Long id,
            String title,
            SessionStatus status,
            Instant startedAt,
            Instant completedAt,
            Integer durationSeconds,
            BigDecimal totalVolumeKg,
            Integer caloriesBurned,
            Integer feelingRating,
            int exerciseCount
    ) {}

    public record SessionDetailResponse(
            Long id,
            Long workoutId,
            Long planDayId,
            Long scheduledWorkoutId,
            String title,
            SessionStatus status,
            Instant startedAt,
            Instant completedAt,
            Integer durationSeconds,
            BigDecimal totalVolumeKg,
            Integer caloriesBurned,
            Integer feelingRating,
            String notes,
            List<SessionExerciseResponse> exercises
    ) {}

    public record PersonalRecordResponse(
            Long id,
            Long exerciseId,
            String exerciseName,
            BigDecimal maxWeightKg,
            BigDecimal estimated1rmKg,
            Integer maxReps,
            Integer bestDurationSec,
            Instant achievedAt
    ) {}
}
