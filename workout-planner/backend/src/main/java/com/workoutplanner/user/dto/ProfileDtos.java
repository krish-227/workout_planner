package com.workoutplanner.user.dto;

import com.workoutplanner.common.enums.FitnessLevel;
import com.workoutplanner.common.enums.GoalType;
import com.workoutplanner.common.enums.UserRole;
import com.workoutplanner.user.enums.Gender;
import com.workoutplanner.user.enums.UnitSystem;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.LocalDate;

public final class ProfileDtos {
    private ProfileDtos() {
    }

    public record ProfileResponse(
            Long userId,
            String email,
            String fullName,
            UserRole role,
            Integer age,
            Gender gender,
            BigDecimal heightCm,
            BigDecimal currentWeightKg,
            BigDecimal targetWeightKg,
            BigDecimal bmi,
            FitnessLevel fitnessLevel,
            GoalType primaryGoal,
            UnitSystem preferredUnit,
            Integer defaultRestSeconds,
            String timezone,
            String avatarUrl
    ) {}

    public record UpdateProfileRequest(
            @Size(min = 2, max = 120) String fullName,
            @Min(13) @Max(120) Integer age,
            Gender gender,
            @DecimalMin("50.0") @DecimalMax("300.0") BigDecimal heightCm,
            @DecimalMin("20.0") @DecimalMax("400.0") BigDecimal currentWeightKg,
            @DecimalMin("20.0") @DecimalMax("400.0") BigDecimal targetWeightKg,
            FitnessLevel fitnessLevel,
            GoalType primaryGoal,
            UnitSystem preferredUnit,
            @Min(5) @Max(600) Integer defaultRestSeconds,
            @Size(max = 64) String timezone,
            @Size(max = 500) String avatarUrl
    ) {}

    public record BodyMetricRequest(
            LocalDate recordedDate,
            @NotNull @DecimalMin("20.0") @DecimalMax("400.0") BigDecimal weightKg,
            @DecimalMin("2.0") @DecimalMax("70.0") BigDecimal bodyFatPct,
            @DecimalMin("30.0") @DecimalMax("250.0") BigDecimal waistCm,
            @Size(max = 300) String notes
    ) {}

    public record BodyMetricResponse(
            Long id,
            LocalDate recordedDate,
            BigDecimal weightKg,
            BigDecimal bodyFatPct,
            BigDecimal waistCm,
            String notes
    ) {}
}
