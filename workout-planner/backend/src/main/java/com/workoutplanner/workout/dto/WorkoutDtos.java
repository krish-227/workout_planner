package com.workoutplanner.workout.dto;

import com.workoutplanner.common.enums.FitnessLevel;
import com.workoutplanner.exercise.enums.MuscleGroup;
import com.workoutplanner.exercise.enums.TrackingType;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public final class WorkoutDtos {
    private WorkoutDtos() {
    }

    public record WorkoutExerciseItemRequest(
            @NotNull Long exerciseId,
            @Min(1) Integer orderIndex,
            @NotNull @Min(1) @Max(20) Integer targetSets,
            @Min(1) @Max(500) Integer targetReps,
            @DecimalMin("0.0") @DecimalMax("1000.0") BigDecimal targetWeightKg,
            @Min(5) @Max(7200) Integer targetDurationSec,
            @Min(0) @Max(600) Integer restSeconds,
            @Size(max = 300) String notes
    ) {}

    public record CreateOrUpdateWorkoutRequest(
            @NotNull Long categoryId,
            @NotBlank @Size(max = 120) String name,
            String description,
            @Min(5) @Max(360) Integer estimatedMinutes,
            FitnessLevel difficultyLevel,
            @NotEmpty @Valid List<WorkoutExerciseItemRequest> exercises
    ) {}

    public record WorkoutExerciseResponse(
            Long id,
            Long exerciseId,
            String exerciseName,
            MuscleGroup primaryMuscle,
            TrackingType trackingType,
            String imageUrl,
            Integer orderIndex,
            Integer targetSets,
            Integer targetReps,
            BigDecimal targetWeightKg,
            Integer targetDurationSec,
            Integer restSeconds,
            String notes
    ) {}

    public record WorkoutSummaryResponse(
            Long id,
            Long categoryId,
            String categoryName,
            String name,
            String description,
            Integer estimatedMinutes,
            FitnessLevel difficultyLevel,
            int exerciseCount,
            Instant updatedAt
    ) {}

    public record WorkoutDetailResponse(
            Long id,
            Long categoryId,
            String categoryName,
            String name,
            String description,
            Integer estimatedMinutes,
            FitnessLevel difficultyLevel,
            List<WorkoutExerciseResponse> exercises,
            Instant updatedAt
    ) {}
}
