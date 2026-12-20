package com.workoutplanner.goal.entity;

import com.workoutplanner.auth.entity.User;
import com.workoutplanner.common.entity.BaseEntity;
import com.workoutplanner.common.enums.GoalType;
import com.workoutplanner.exercise.entity.Exercise;
import com.workoutplanner.goal.enums.GoalStatus;
import com.workoutplanner.goal.enums.GoalUnit;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(name = "fitness_goals")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class FitnessGoal extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Enumerated(EnumType.STRING)
    @Column(name = "goal_type", nullable = false, length = 30)
    private GoalType goalType;

    @Column(nullable = false, length = 140)
    private String title;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "target_exercise_id")
    private Exercise targetExercise;

    @Column(name = "start_value", nullable = false, precision = 8, scale = 2)
    private BigDecimal startValue;

    @Column(name = "current_value", nullable = false, precision = 8, scale = 2)
    private BigDecimal currentValue;

    @Column(name = "target_value", nullable = false, precision = 8, scale = 2)
    private BigDecimal targetValue;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private GoalUnit unit;

    @Column(name = "start_date", nullable = false)
    private LocalDate startDate;

    @Column(name = "target_date")
    private LocalDate targetDate;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    @Builder.Default
    private GoalStatus status = GoalStatus.ACTIVE;

    @Column(name = "achieved_at")
    private Instant achievedAt;
}
