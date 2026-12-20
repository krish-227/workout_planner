package com.workoutplanner.user.entity;

import com.workoutplanner.auth.entity.User;
import com.workoutplanner.common.entity.BaseEntity;
import com.workoutplanner.common.enums.FitnessLevel;
import com.workoutplanner.common.enums.GoalType;
import com.workoutplanner.user.enums.Gender;
import com.workoutplanner.user.enums.UnitSystem;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;

@Entity
@Table(name = "user_profiles")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UserProfile extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false, unique = true)
    private User user;

    @Column
    private Integer age;

    @Enumerated(EnumType.STRING)
    @Column(length = 25)
    private Gender gender;

    @Column(name = "height_cm", precision = 5, scale = 2)
    private BigDecimal heightCm;

    @Column(name = "current_weight_kg", precision = 5, scale = 2)
    private BigDecimal currentWeightKg;

    @Column(name = "target_weight_kg", precision = 5, scale = 2)
    private BigDecimal targetWeightKg;

    @Enumerated(EnumType.STRING)
    @Column(name = "fitness_level", nullable = false, length = 20)
    @Builder.Default
    private FitnessLevel fitnessLevel = FitnessLevel.BEGINNER;

    @Enumerated(EnumType.STRING)
    @Column(name = "primary_goal", nullable = false, length = 30)
    @Builder.Default
    private GoalType primaryGoal = GoalType.GENERAL_FITNESS;

    @Enumerated(EnumType.STRING)
    @Column(name = "preferred_unit", nullable = false, length = 10)
    @Builder.Default
    private UnitSystem preferredUnit = UnitSystem.METRIC;

    @Column(name = "default_rest_seconds", nullable = false)
    @Builder.Default
    private Integer defaultRestSeconds = 60;

    @Column(nullable = false, length = 64)
    @Builder.Default
    private String timezone = "UTC";

    @Column(name = "avatar_url", length = 500)
    private String avatarUrl;
}
