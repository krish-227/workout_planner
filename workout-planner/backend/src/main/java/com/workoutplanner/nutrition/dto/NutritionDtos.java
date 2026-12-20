package com.workoutplanner.nutrition.dto;

import com.workoutplanner.nutrition.enums.MealType;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public final class NutritionDtos {
    private NutritionDtos() {
    }

    public record NutritionTargetDto(
            @NotNull @Min(800) @Max(10000) Integer dailyCalories,
            @NotNull @Min(10) @Max(600) Integer dailyProteinG,
            @NotNull @Min(10) @Max(1200) Integer dailyCarbsG,
            @NotNull @Min(10) @Max(400) Integer dailyFatsG,
            @NotNull @Min(500) @Max(10000) Integer dailyWaterMl
    ) {}

    public record LogMealRequest(
            LocalDate logDate,
            @NotNull MealType mealType,
            @NotBlank @Size(max = 150) String foodName,
            @Size(max = 60) String servingSize,
            @NotNull @Min(0) @Max(10000) Integer calories,
            @DecimalMin("0.0") BigDecimal proteinG,
            @DecimalMin("0.0") BigDecimal carbsG,
            @DecimalMin("0.0") BigDecimal fatsG
    ) {}

    public record MealLogResponse(
            Long id,
            LocalDate logDate,
            MealType mealType,
            String foodName,
            String servingSize,
            Integer calories,
            BigDecimal proteinG,
            BigDecimal carbsG,
            BigDecimal fatsG,
            Instant loggedAt
    ) {}

    public record LogWaterRequest(
            LocalDate logDate,
            @NotNull @Min(10) @Max(5000) Integer amountMl
    ) {}

    public record WaterLogResponse(
            Long id,
            LocalDate logDate,
            Integer amountMl,
            Instant loggedAt
    ) {}

    public record NutritionTotals(
            int totalCalories,
            BigDecimal totalProteinG,
            BigDecimal totalCarbsG,
            BigDecimal totalFatsG,
            int totalWaterMl
    ) {}

    public record DailyNutritionResponse(
            LocalDate date,
            NutritionTargetDto targets,
            NutritionTotals consumed,
            int remainingCalories,
            int remainingWaterMl,
            List<MealLogResponse> meals,
            List<WaterLogResponse> waterLogs
    ) {}
}
