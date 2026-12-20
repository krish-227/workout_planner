package com.workoutplanner.adapter.dto;

import com.workoutplanner.auth.dto.AuthDtos.AuthUserSummary;
import com.workoutplanner.common.enums.FitnessLevel;
import com.workoutplanner.common.enums.GoalType;
import com.workoutplanner.goal.enums.GoalStatus;
import com.workoutplanner.nutrition.enums.MealType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public final class FrontendAdapterDtos {
    private FrontendAdapterDtos() {
    }

    public record FrontendAuthResponse(
            String token,
            String accessToken,
            String refreshToken,
            String tokenType,
            long expiresInMs,
            AuthUserSummary user
    ) {}

    public record WeeklyVolumePoint(String week, long volume) {}

    public record ProgressSummaryResponse(
            String volumeGain,
            long sessionsCompleted,
            double avgRpe,
            int streak,
            int readiness,
            long weeklyVolume,
            String weeklyVolumeChange,
            List<WeeklyVolumePoint> volumeData
    ) {}

    public record FrontendExerciseResponse(
            Long id,
            String name,
            String group,
            String equipment,
            String level,
            String sets,
            int restSec,
            String description,
            String instructions,
            String imageUrl,
            String videoUrl
    ) {}

    public record FrontendPlanResponse(
            String id,
            Long dbId,
            String title,
            String days,
            String focus,
            String load,
            boolean active
    ) {}

    public record ActivatePlanRequest(@NotBlank String planId) {}

    public record ActivatePlanResponse(
            String message,
            String activePlanId,
            FrontendPlanResponse plan
    ) {}

    public record SaveCustomWorkoutRequest(
            Long id,
            @NotBlank String title,
            @NotNull List<String> exercises
    ) {}

    public record CustomWorkoutResponse(
            Long id,
            String title,
            List<String> exercises,
            String message
    ) {}

    public record ActiveSetResponse(
            Long id,
            String name,
            String weight,
            String reps,
            int restSec,
            boolean done
    ) {}

    public record ActiveSessionResponse(
            Long sessionId,
            String title,
            List<ActiveSetResponse> sets
    ) {}

    public record AddActiveSetRequest(
            @NotBlank String name,
            String weight,
            String reps,
            Integer restSec
    ) {}

    public record StartActiveSessionRequest(
            Long workoutId,
            String title,
            List<String> exercises
    ) {}

    public record CompleteActiveSessionRequest(
            Integer rpe,
            String notes
    ) {}

    public record ToggleSetRequest(@NotNull Boolean done) {}

    public record FrontendGoalResponse(
            Long id,
            String label,
            BigDecimal current,
            BigDecimal target,
            String unit,
            GoalStatus status
    ) {}

    public record CreateFrontendGoalRequest(
            @NotBlank String label,
            BigDecimal current,
            @NotNull BigDecimal target,
            String unit
    ) {}

    public record PatchGoalRequest(
            BigDecimal current,
            BigDecimal target,
            String label,
            GoalStatus status
    ) {}

    public record FrontendReminderResponse(
            Long id,
            String title,
            String time,
            boolean enabled
    ) {}

    public record CreateFrontendReminderRequest(
            @NotBlank String title,
            String time
    ) {}

    public record ToggleReminderRequest(@NotNull Boolean enabled) {}

    public record FrontendScheduleItem(
            Long id,
            String day,
            LocalDate date,
            String session,
            String time,
            String status
    ) {}

    public record CreateFrontendScheduleRequest(
            @NotBlank String session,
            LocalDate date,
            String time,
            Long workoutId
    ) {}

    public record UpdateFrontendScheduleStatusRequest(@NotBlank String status) {}

    public record FrontendMealItem(
            Long id,
            MealType mealType,
            String foodName,
            int calories,
            BigDecimal proteinG,
            BigDecimal carbsG,
            BigDecimal fatsG
    ) {}

    public record FrontendDietSummary(
            int calories,
            int targetCalories,
            int proteinG,
            int carbsG,
            int fatsG,
            int waterMl,
            int targetWaterMl,
            List<FrontendMealItem> meals
    ) {}

    public record LogFrontendMealRequest(
            MealType mealType,
            @NotBlank String foodName,
            @NotNull Integer calories,
            BigDecimal proteinG,
            BigDecimal carbsG,
            BigDecimal fatsG
    ) {}

    public record LogFrontendWaterRequest(@NotNull Integer amountMl) {}

    public record FrontendProfileResponse(
            Long id,
            String fullName,
            String email,
            String preferredUnit,
            Integer defaultRestSeconds,
            BigDecimal currentWeightKg,
            BigDecimal targetWeightKg,
            FitnessLevel fitnessLevel,
            GoalType primaryGoal
    ) {}

    public record UpdateFrontendProfileRequest(
            String fullName,
            String preferredUnit,
            Integer defaultRestSeconds,
            BigDecimal currentWeightKg,
            BigDecimal targetWeightKg,
            FitnessLevel fitnessLevel,
            GoalType primaryGoal
    ) {}
}
