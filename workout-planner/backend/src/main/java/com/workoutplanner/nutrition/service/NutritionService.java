package com.workoutplanner.nutrition.service;

import com.workoutplanner.auth.entity.User;
import com.workoutplanner.auth.repository.UserRepository;
import com.workoutplanner.common.exception.ResourceNotFoundException;
import com.workoutplanner.nutrition.dto.NutritionDtos.*;
import com.workoutplanner.nutrition.entity.MealLog;
import com.workoutplanner.nutrition.entity.NutritionTarget;
import com.workoutplanner.nutrition.entity.WaterIntakeLog;
import com.workoutplanner.nutrition.repository.MealLogRepository;
import com.workoutplanner.nutrition.repository.NutritionTargetRepository;
import com.workoutplanner.nutrition.repository.WaterIntakeLogRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

@Service
@RequiredArgsConstructor
public class NutritionService {

    private final NutritionTargetRepository targetRepository;
    private final MealLogRepository mealLogRepository;
    private final WaterIntakeLogRepository waterLogRepository;
    private final UserRepository userRepository;

    @Transactional
    public NutritionTargetDto getTargets(Long userId) {
        NutritionTarget target = getOrCreateTarget(userId);
        return toTargetDto(target);
    }

    @Transactional
    public NutritionTargetDto updateTargets(Long userId, NutritionTargetDto dto) {
        NutritionTarget target = getOrCreateTarget(userId);
        target.setDailyCalories(dto.dailyCalories());
        target.setDailyProteinG(dto.dailyProteinG());
        target.setDailyCarbsG(dto.dailyCarbsG());
        target.setDailyFatsG(dto.dailyFatsG());
        target.setDailyWaterMl(dto.dailyWaterMl());
        return toTargetDto(targetRepository.save(target));
    }

    @Transactional
    public MealLogResponse logMeal(Long userId, LogMealRequest request) {
        User user = findUser(userId);
        MealLog meal = MealLog.builder()
                .user(user)
                .logDate(request.logDate() != null ? request.logDate() : LocalDate.now())
                .mealType(request.mealType())
                .foodName(request.foodName().trim())
                .servingSize(request.servingSize())
                .calories(request.calories())
                .proteinG(request.proteinG() != null ? request.proteinG() : BigDecimal.ZERO)
                .carbsG(request.carbsG() != null ? request.carbsG() : BigDecimal.ZERO)
                .fatsG(request.fatsG() != null ? request.fatsG() : BigDecimal.ZERO)
                .loggedAt(Instant.now())
                .build();
        return toMealResponse(mealLogRepository.save(meal));
    }

    @Transactional
    public MealLogResponse updateMeal(Long userId, Long mealId, LogMealRequest request) {
        MealLog meal = mealLogRepository.findByIdAndUserId(mealId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Meal log not found"));
        if (request.logDate() != null) meal.setLogDate(request.logDate());
        meal.setMealType(request.mealType());
        meal.setFoodName(request.foodName().trim());
        meal.setServingSize(request.servingSize());
        meal.setCalories(request.calories());
        meal.setProteinG(request.proteinG() != null ? request.proteinG() : BigDecimal.ZERO);
        meal.setCarbsG(request.carbsG() != null ? request.carbsG() : BigDecimal.ZERO);
        meal.setFatsG(request.fatsG() != null ? request.fatsG() : BigDecimal.ZERO);
        return toMealResponse(mealLogRepository.save(meal));
    }

    @Transactional
    public void deleteMeal(Long userId, Long mealId) {
        MealLog meal = mealLogRepository.findByIdAndUserId(mealId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Meal log not found"));
        mealLogRepository.delete(meal);
    }

    @Transactional
    public WaterLogResponse logWater(Long userId, LogWaterRequest request) {
        User user = findUser(userId);
        WaterIntakeLog water = WaterIntakeLog.builder()
                .user(user)
                .logDate(request.logDate() != null ? request.logDate() : LocalDate.now())
                .amountMl(request.amountMl())
                .loggedAt(Instant.now())
                .build();
        return toWaterResponse(waterLogRepository.save(water));
    }

    @Transactional
    public void deleteWater(Long userId, Long waterId) {
        WaterIntakeLog water = waterLogRepository.findByIdAndUserId(waterId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Water intake log not found"));
        waterLogRepository.delete(water);
    }

    @Transactional
    public DailyNutritionResponse getDailyNutrition(Long userId, LocalDate date) {
        LocalDate targetDate = date != null ? date : LocalDate.now();
        NutritionTargetDto targets = getTargets(userId);

        List<MealLog> meals = mealLogRepository.findByUserIdAndLogDateOrderByLoggedAtAsc(userId, targetDate);
        List<WaterIntakeLog> waters = waterLogRepository.findByUserIdAndLogDateOrderByLoggedAtAsc(userId, targetDate);

        int calories = meals.stream().mapToInt(MealLog::getCalories).sum();
        BigDecimal protein = meals.stream().map(MealLog::getProteinG).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal carbs = meals.stream().map(MealLog::getCarbsG).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal fats = meals.stream().map(MealLog::getFatsG).reduce(BigDecimal.ZERO, BigDecimal::add);
        int waterMl = waters.stream().mapToInt(WaterIntakeLog::getAmountMl).sum();

        return new DailyNutritionResponse(
                targetDate,
                targets,
                new NutritionTotals(calories, protein, carbs, fats, waterMl),
                Math.max(0, targets.dailyCalories() - calories),
                Math.max(0, targets.dailyWaterMl() - waterMl),
                meals.stream().map(this::toMealResponse).toList(),
                waters.stream().map(this::toWaterResponse).toList()
        );
    }

    private NutritionTarget getOrCreateTarget(Long userId) {
        return targetRepository.findByUserId(userId)
                .orElseGet(() -> targetRepository.save(NutritionTarget.builder().user(findUser(userId)).build()));
    }

    private User findUser(Long userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
    }

    private NutritionTargetDto toTargetDto(NutritionTarget t) {
        return new NutritionTargetDto(t.getDailyCalories(), t.getDailyProteinG(),
                t.getDailyCarbsG(), t.getDailyFatsG(), t.getDailyWaterMl());
    }

    private MealLogResponse toMealResponse(MealLog m) {
        return new MealLogResponse(m.getId(), m.getLogDate(), m.getMealType(), m.getFoodName(),
                m.getServingSize(), m.getCalories(), m.getProteinG(), m.getCarbsG(), m.getFatsG(), m.getLoggedAt());
    }

    private WaterLogResponse toWaterResponse(WaterIntakeLog w) {
        return new WaterLogResponse(w.getId(), w.getLogDate(), w.getAmountMl(), w.getLoggedAt());
    }
}
