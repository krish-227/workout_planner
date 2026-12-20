package com.workoutplanner.tracking.repository;

import com.workoutplanner.tracking.entity.WorkoutSession;
import com.workoutplanner.tracking.enums.SessionStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface WorkoutSessionRepository extends JpaRepository<WorkoutSession, Long> {
    Optional<WorkoutSession> findByIdAndUserId(Long id, Long userId);
    Optional<WorkoutSession> findFirstByUserIdAndStatusOrderByStartedAtDesc(Long userId, SessionStatus status);
    Page<WorkoutSession> findByUserIdOrderByStartedAtDesc(Long userId, Pageable pageable);
    List<WorkoutSession> findByUserIdAndStatusAndCompletedAtBetweenOrderByCompletedAtAsc(
            Long userId, SessionStatus status, Instant from, Instant to);
    List<WorkoutSession> findByUserIdAndStatusOrderByCompletedAtDesc(Long userId, SessionStatus status);
    long countByUserIdAndStatus(Long userId, SessionStatus status);
    long countByStatus(SessionStatus status);
}
