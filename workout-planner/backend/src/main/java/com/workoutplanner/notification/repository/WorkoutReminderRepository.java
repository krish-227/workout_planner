package com.workoutplanner.notification.repository;

import com.workoutplanner.notification.entity.WorkoutReminder;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface WorkoutReminderRepository extends JpaRepository<WorkoutReminder, Long> {
    List<WorkoutReminder> findByUserIdOrderByCreatedAtDesc(Long userId);
    Optional<WorkoutReminder> findByIdAndUserId(Long id, Long userId);
    List<WorkoutReminder> findByEnabledTrueAndLastTriggeredAtIsNull();
}
