package com.workoutplanner.tracking.entity;

import com.workoutplanner.auth.entity.User;
import com.workoutplanner.common.entity.BaseEntity;
import com.workoutplanner.exercise.entity.Exercise;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "personal_records", uniqueConstraints = {
        @UniqueConstraint(name = "uq_personal_record_user_exercise", columnNames = {"user_id", "exercise_id"})
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PersonalRecord extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "exercise_id", nullable = false)
    private Exercise exercise;

    @Column(name = "max_weight_kg", precision = 6, scale = 2)
    private BigDecimal maxWeightKg;

    @Column(name = "estimated_1rm_kg", precision = 6, scale = 2)
    private BigDecimal estimated1rmKg;

    @Column(name = "max_reps")
    private Integer maxReps;

    @Column(name = "best_duration_sec")
    private Integer bestDurationSec;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "achieved_session_id")
    private WorkoutSession achievedSession;

    @Column(name = "achieved_at", nullable = false)
    @Builder.Default
    private Instant achievedAt = Instant.now();
}
