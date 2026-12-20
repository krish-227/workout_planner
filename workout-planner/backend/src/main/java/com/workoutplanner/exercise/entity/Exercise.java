package com.workoutplanner.exercise.entity;

import com.workoutplanner.auth.entity.User;
import com.workoutplanner.common.entity.BaseEntity;
import com.workoutplanner.common.enums.FitnessLevel;
import com.workoutplanner.exercise.enums.EquipmentType;
import com.workoutplanner.exercise.enums.MuscleGroup;
import com.workoutplanner.exercise.enums.TrackingType;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;

@Entity
@Table(name = "exercises")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Exercise extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "category_id", nullable = false)
    private WorkoutCategory category;

    @Column(nullable = false, unique = true, length = 120)
    private String name;

    @Column(nullable = false, unique = true, length = 120)
    private String slug;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String description;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String instructions;

    @Enumerated(EnumType.STRING)
    @Column(name = "primary_muscle", nullable = false, length = 40)
    private MuscleGroup primaryMuscle;

    @Column(name = "secondary_muscles", length = 255)
    private String secondaryMuscles;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 40)
    private EquipmentType equipment;

    @Enumerated(EnumType.STRING)
    @Column(name = "difficulty_level", nullable = false, length = 20)
    private FitnessLevel difficultyLevel;

    @Enumerated(EnumType.STRING)
    @Column(name = "tracking_type", nullable = false, length = 25)
    @Builder.Default
    private TrackingType trackingType = TrackingType.WEIGHT_REPS;

    @Column(name = "image_url", length = 500)
    private String imageUrl;

    @Column(name = "video_url", length = 500)
    private String videoUrl;

    @Column(name = "calories_per_min", precision = 4, scale = 2)
    private BigDecimal caloriesPerMin;

    @Column(name = "is_active", nullable = false)
    @Builder.Default
    private boolean active = true;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "created_by")
    private User createdBy;
}
