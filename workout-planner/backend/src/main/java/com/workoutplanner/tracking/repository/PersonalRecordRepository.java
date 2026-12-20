package com.workoutplanner.tracking.repository;

import com.workoutplanner.tracking.entity.PersonalRecord;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface PersonalRecordRepository extends JpaRepository<PersonalRecord, Long> {
    Optional<PersonalRecord> findByUserIdAndExerciseId(Long userId, Long exerciseId);
    List<PersonalRecord> findByUserIdOrderByAchievedAtDesc(Long userId);
}
