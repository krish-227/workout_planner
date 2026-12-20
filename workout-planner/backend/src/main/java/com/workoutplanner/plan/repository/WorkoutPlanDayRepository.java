package com.workoutplanner.plan.repository;

import com.workoutplanner.plan.entity.WorkoutPlanDay;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface WorkoutPlanDayRepository extends JpaRepository<WorkoutPlanDay, Long> {
    Optional<WorkoutPlanDay> findByIdAndPlanUserId(Long id, Long userId);
}
