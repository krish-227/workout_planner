package com.workoutplanner.plan.entity;

import com.workoutplanner.common.entity.BaseEntity;
import com.workoutplanner.exercise.entity.Exercise;
import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "workout_plan_exercises")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class WorkoutPlanExercise extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "plan_day_id", nullable = false)
    private WorkoutPlanDay planDay;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "exercise_id", nullable = false)
    private Exercise exercise;

    @Column(name = "order_index", nullable = false)
    private Integer orderIndex;

    @Column(name = "target_sets", nullable = false)
    @Builder.Default
    private Integer targetSets = 3;

    @Column(name = "target_reps", length = 20)
    private String targetReps;

    @Column(name = "target_duration_sec")
    private Integer targetDurationSec;

    @Column(name = "rest_seconds", nullable = false)
    @Builder.Default
    private Integer restSeconds = 60;

    @Column(length = 300)
    private String notes;
}
