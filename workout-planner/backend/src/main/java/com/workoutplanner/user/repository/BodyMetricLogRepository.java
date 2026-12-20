package com.workoutplanner.user.repository;

import com.workoutplanner.user.entity.BodyMetricLog;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface BodyMetricLogRepository extends JpaRepository<BodyMetricLog, Long> {
    Optional<BodyMetricLog> findByUserIdAndRecordedDate(Long userId, LocalDate recordedDate);
    List<BodyMetricLog> findByUserIdAndRecordedDateBetweenOrderByRecordedDateAsc(Long userId, LocalDate from, LocalDate to);
    List<BodyMetricLog> findTop30ByUserIdOrderByRecordedDateDesc(Long userId);
}
