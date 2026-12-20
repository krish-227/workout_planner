package com.workoutplanner.plan.entity;

import com.workoutplanner.auth.entity.User;
import com.workoutplanner.common.entity.BaseEntity;
import com.workoutplanner.common.enums.FitnessLevel;
import com.workoutplanner.common.enums.GoalType;
import com.workoutplanner.exercise.entity.WorkoutCategory;
import jakarta.persistence.*;
import lombok.*;

import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "workout_plans")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class WorkoutPlan extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id")
    private User user;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "source_template_id")
    private WorkoutPlan sourceTemplate;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "category_id", nullable = false)
    private WorkoutCategory category;

    @Column(length = 40)
    private String code;

    @Column(nullable = false, length = 140)
    private String title;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(name = "goal_type", nullable = false, length = 30)
    private GoalType goalType;

    @Enumerated(EnumType.STRING)
    @Column(name = "difficulty_level", nullable = false, length = 20)
    private FitnessLevel difficultyLevel;

    @Column(name = "duration_weeks", nullable = false)
    @Builder.Default
    private Integer durationWeeks = 4;

    @Column(name = "days_per_week", nullable = false)
    @Builder.Default
    private Integer daysPerWeek = 3;

    @Column(name = "is_template", nullable = false)
    @Builder.Default
    private boolean template = false;

    @Column(name = "is_active", nullable = false)
    @Builder.Default
    private boolean active = true;

    @Column(name = "cover_image_url", length = 500)
    private String coverImageUrl;

    @OneToMany(mappedBy = "plan", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("dayNumber ASC")
    @Builder.Default
    private List<WorkoutPlanDay> days = new ArrayList<>();
}
