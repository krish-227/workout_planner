package com.workoutplanner.plan.dto;

import com.workoutplanner.common.enums.FitnessLevel;
import com.workoutplanner.common.enums.GoalType;
import com.workoutplanner.exercise.enums.MuscleGroup;
import com.workoutplanner.exercise.enums.TrackingType;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

public final class PlanDtos {
    private PlanDtos() {
    }

    public record PlanExerciseDto(
            Long id,
            Long exerciseId,
            String exerciseName,
            MuscleGroup primaryMuscle,
            TrackingType trackingType,
            String imageUrl,
            Integer orderIndex,
            Integer targetSets,
            String targetReps,
            Integer targetDurationSec,
            Integer restSeconds,
            String notes
    ) {}

    public record PlanDayDto(
            Long id,
            Integer dayNumber,
            String title,
            String focusArea,
            boolean restDay,
            Integer estimatedMinutes,
            List<PlanExerciseDto> exercises
    ) {}

    public record PlanSummaryResponse(
            Long id,
            Long categoryId,
            String categoryName,
            String title,
            String description,
            GoalType goalType,
            FitnessLevel difficultyLevel,
            Integer durationWeeks,
            Integer daysPerWeek,
            boolean template,
            String coverImageUrl,
            int totalDays
    ) {}

    public record PlanDetailResponse(
            Long id,
            Long sourceTemplateId,
            Long categoryId,
            String categoryName,
            String title,
            String description,
            GoalType goalType,
            FitnessLevel difficultyLevel,
            Integer durationWeeks,
            Integer daysPerWeek,
            boolean template,
            String coverImageUrl,
            List<PlanDayDto> days
    ) {}

    public record RecommendPlanRequest(
            GoalType goalType,
            FitnessLevel fitnessLevel,
            @Min(1) @Max(7) Integer daysPerWeek
    ) {}

    public record EnrollPlanRequest(
            boolean autoSchedule,
            LocalDate startDate,
            LocalTime preferredTime
    ) {}

    public record PlanExerciseCreateRequest(
            @NotNull Long exerciseId,
            Integer orderIndex,
            @NotNull @Min(1) @Max(20) Integer targetSets,
            String targetReps,
            Integer targetDurationSec,
            Integer restSeconds,
            String notes
    ) {}

    public record PlanDayCreateRequest(
            @NotNull @Min(1) @Max(7) Integer dayNumber,
            @NotBlank @Size(max = 100) String title,
            @Size(max = 100) String focusArea,
            boolean restDay,
            Integer estimatedMinutes,
            @Valid List<PlanExerciseCreateRequest> exercises
    ) {}

    public record PlanUpsertRequest(
            @NotNull Long categoryId,
            @NotBlank @Size(max = 140) String title,
            String description,
            @NotNull GoalType goalType,
            @NotNull FitnessLevel difficultyLevel,
            @NotNull @Min(1) @Max(52) Integer durationWeeks,
            @NotNull @Min(1) @Max(7) Integer daysPerWeek,
            String coverImageUrl,
            @NotEmpty @Valid List<PlanDayCreateRequest> days
    ) {}
}
