package com.workoutplanner.goal.repository;

import com.workoutplanner.goal.entity.FitnessGoal;
import com.workoutplanner.goal.enums.GoalStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface FitnessGoalRepository extends JpaRepository<FitnessGoal, Long> {
    List<FitnessGoal> findByUserIdOrderByStatusAscCreatedAtDesc(Long userId);
    List<FitnessGoal> findByUserIdAndStatus(Long userId, GoalStatus status);
    Optional<FitnessGoal> findByIdAndUserId(Long id, Long userId);
    long countByUserIdAndStatus(Long userId, GoalStatus status);
}
