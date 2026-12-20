package com.workoutplanner.nutrition.repository;

import com.workoutplanner.nutrition.entity.MealLog;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface MealLogRepository extends JpaRepository<MealLog, Long> {
    List<MealLog> findByUserIdAndLogDateOrderByLoggedAtAsc(Long userId, LocalDate logDate);
    List<MealLog> findByUserIdAndLogDateBetweenOrderByLogDateAsc(Long userId, LocalDate from, LocalDate to);
    Optional<MealLog> findByIdAndUserId(Long id, Long userId);
}
