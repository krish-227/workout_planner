package com.workoutplanner.nutrition.repository;

import com.workoutplanner.nutrition.entity.WaterIntakeLog;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface WaterIntakeLogRepository extends JpaRepository<WaterIntakeLog, Long> {
    List<WaterIntakeLog> findByUserIdAndLogDateOrderByLoggedAtAsc(Long userId, LocalDate logDate);
    List<WaterIntakeLog> findByUserIdAndLogDateBetweenOrderByLogDateAsc(Long userId, LocalDate from, LocalDate to);
    Optional<WaterIntakeLog> findByIdAndUserId(Long id, Long userId);
}
