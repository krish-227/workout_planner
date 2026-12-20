package com.workoutplanner.plan.entity;

import com.workoutplanner.common.entity.BaseEntity;
import jakarta.persistence.*;
import lombok.*;

import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "workout_plan_days", uniqueConstraints = {
        @UniqueConstraint(name = "uq_plan_day_number", columnNames = {"plan_id", "day_number"})
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class WorkoutPlanDay extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "plan_id", nullable = false)
    private WorkoutPlan plan;

    @Column(name = "day_number", nullable = false)
    private Integer dayNumber;

    @Column(nullable = false, length = 100)
    private String title;

    @Column(name = "focus_area", length = 100)
    private String focusArea;

    @Column(name = "is_rest_day", nullable = false)
    @Builder.Default
    private boolean restDay = false;

    @Column(name = "estimated_minutes")
    private Integer estimatedMinutes;

    @OneToMany(mappedBy = "planDay", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("orderIndex ASC")
    @Builder.Default
    private List<WorkoutPlanExercise> exercises = new ArrayList<>();
}
