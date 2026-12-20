package com.workoutplanner.nutrition.controller;

import com.workoutplanner.common.dto.MessageResponse;
import com.workoutplanner.nutrition.dto.NutritionDtos.*;
import com.workoutplanner.nutrition.service.NutritionService;
import com.workoutplanner.security.SecurityUtils;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;

@RestController
@RequestMapping("/api/v1/nutrition")
@RequiredArgsConstructor
@Tag(name = "Diet & Nutrition", description = "Track daily calories, macros, meals, and water consumption")
public class NutritionController {

    private final NutritionService nutritionService;

    @GetMapping("/targets")
    @Operation(summary = "Get daily nutrition and hydration targets")
    public NutritionTargetDto getTargets() {
        return nutritionService.getTargets(SecurityUtils.currentUserId());
    }

    @PutMapping("/targets")
    @Operation(summary = "Update daily nutrition and hydration targets")
    public NutritionTargetDto updateTargets(@Valid @RequestBody NutritionTargetDto request) {
        return nutritionService.updateTargets(SecurityUtils.currentUserId(), request);
    }

    @GetMapping("/daily")
    @Operation(summary = "Get daily nutrition summary, meals, and water intake")
    public DailyNutritionResponse getDaily(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return nutritionService.getDailyNutrition(SecurityUtils.currentUserId(), date);
    }

    @PostMapping("/meals")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Log a meal")
    public MealLogResponse logMeal(@Valid @RequestBody LogMealRequest request) {
        return nutritionService.logMeal(SecurityUtils.currentUserId(), request);
    }

    @PutMapping("/meals/{id}")
    @Operation(summary = "Update a meal log")
    public MealLogResponse updateMeal(@PathVariable Long id, @Valid @RequestBody LogMealRequest request) {
        return nutritionService.updateMeal(SecurityUtils.currentUserId(), id, request);
    }

    @DeleteMapping("/meals/{id}")
    @Operation(summary = "Delete a meal log")
    public MessageResponse deleteMeal(@PathVariable Long id) {
        nutritionService.deleteMeal(SecurityUtils.currentUserId(), id);
        return MessageResponse.of("Meal log deleted");
    }

    @PostMapping("/water")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Log water intake in ml")
    public WaterLogResponse logWater(@Valid @RequestBody LogWaterRequest request) {
        return nutritionService.logWater(SecurityUtils.currentUserId(), request);
    }

    @DeleteMapping("/water/{id}")
    @Operation(summary = "Delete a water intake entry")
    public MessageResponse deleteWater(@PathVariable Long id) {
        nutritionService.deleteWater(SecurityUtils.currentUserId(), id);
        return MessageResponse.of("Water log deleted");
    }
}
