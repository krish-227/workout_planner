package com.workoutplanner.plan.repository;

import com.workoutplanner.common.enums.FitnessLevel;
import com.workoutplanner.common.enums.GoalType;
import com.workoutplanner.plan.entity.WorkoutPlan;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface WorkoutPlanRepository extends JpaRepository<WorkoutPlan, Long> {

    @Query("""
        SELECT p FROM WorkoutPlan p
        WHERE p.template = true AND p.active = true
          AND (:goalType IS NULL OR p.goalType = :goalType)
          AND (:difficulty IS NULL OR p.difficultyLevel = :difficulty)
          AND (:categoryId IS NULL OR p.category.id = :categoryId)
        ORDER BY p.id ASC
        """)
    List<WorkoutPlan> findTemplates(
            @Param("goalType") GoalType goalType,
            @Param("difficulty") FitnessLevel difficulty,
            @Param("categoryId") Long categoryId
    );

    List<WorkoutPlan> findByUserIdAndTemplateFalseAndActiveTrueOrderByUpdatedAtDesc(Long userId);
    Optional<WorkoutPlan> findByIdAndUserId(Long id, Long userId);
    Optional<WorkoutPlan> findByCodeAndTemplateTrueAndActiveTrue(String code);
    long countByTemplateTrueAndActiveTrue();
    long countByTemplateFalseAndActiveTrue();
}
