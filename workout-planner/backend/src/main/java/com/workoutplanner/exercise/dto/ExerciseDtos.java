package com.workoutplanner.exercise.dto;

import com.workoutplanner.common.enums.FitnessLevel;
import com.workoutplanner.exercise.enums.EquipmentType;
import com.workoutplanner.exercise.enums.MuscleGroup;
import com.workoutplanner.exercise.enums.TrackingType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public final class ExerciseDtos {
    private ExerciseDtos() {
    }

    public record CategoryResponse(
            Long id,
            String name,
            String slug,
            String description,
            String iconName,
            String colorHex,
            Integer displayOrder,
            boolean active
    ) {}

    public record CategoryRequest(
            @NotBlank @Size(max = 80) String name,
            @Size(max = 80) String slug,
            String description,
            @Size(max = 60) String iconName,
            @Size(max = 7) String colorHex,
            Integer displayOrder,
            Boolean active
    ) {}

    public record ExerciseSummaryResponse(
            Long id,
            Long categoryId,
            String categoryName,
            String categorySlug,
            String name,
            String slug,
            MuscleGroup primaryMuscle,
            EquipmentType equipment,
            FitnessLevel difficultyLevel,
            TrackingType trackingType,
            String imageUrl,
            BigDecimal caloriesPerMin
    ) {}

    public record ExerciseDetailResponse(
            Long id,
            Long categoryId,
            String categoryName,
            String categorySlug,
            String name,
            String slug,
            String description,
            String instructions,
            MuscleGroup primaryMuscle,
            String secondaryMuscles,
            EquipmentType equipment,
            FitnessLevel difficultyLevel,
            TrackingType trackingType,
            String imageUrl,
            String videoUrl,
            BigDecimal caloriesPerMin,
            boolean active
    ) {}

    public record ExerciseUpsertRequest(
            @NotNull Long categoryId,
            @NotBlank @Size(max = 120) String name,
            @Size(max = 120) String slug,
            @NotBlank String description,
            @NotBlank String instructions,
            @NotNull MuscleGroup primaryMuscle,
            @Size(max = 255) String secondaryMuscles,
            @NotNull EquipmentType equipment,
            @NotNull FitnessLevel difficultyLevel,
            TrackingType trackingType,
            @Size(max = 500) String imageUrl,
            @Size(max = 500) String videoUrl,
            BigDecimal caloriesPerMin,
            Boolean active
    ) {}
}
