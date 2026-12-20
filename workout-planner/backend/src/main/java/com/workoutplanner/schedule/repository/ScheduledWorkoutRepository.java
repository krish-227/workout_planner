package com.workoutplanner.schedule.repository;

import com.workoutplanner.schedule.entity.ScheduledWorkout;
import com.workoutplanner.schedule.enums.ScheduleStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ScheduledWorkoutRepository extends JpaRepository<ScheduledWorkout, Long> {
    List<ScheduledWorkout> findByUserIdAndScheduledDateBetweenOrderByScheduledDateAscScheduledTimeAsc(
            Long userId, LocalDate from, LocalDate to);
    List<ScheduledWorkout> findByUserIdAndScheduledDateOrderByScheduledTimeAsc(Long userId, LocalDate date);
    Optional<ScheduledWorkout> findByIdAndUserId(Long id, Long userId);
    void deleteByUserIdAndRecurrenceGroupId(Long userId, UUID recurrenceGroupId);
    List<ScheduledWorkout> findByStatusAndScheduledDateBetween(ScheduleStatus status, LocalDate from, LocalDate to);
}
