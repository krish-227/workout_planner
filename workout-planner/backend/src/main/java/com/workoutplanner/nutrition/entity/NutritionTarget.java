package com.workoutplanner.nutrition.entity;

import com.workoutplanner.auth.entity.User;
import com.workoutplanner.common.entity.BaseEntity;
import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "nutrition_targets")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class NutritionTarget extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false, unique = true)
    private User user;

    @Column(name = "daily_calories", nullable = false)
    @Builder.Default
    private Integer dailyCalories = 2000;

    @Column(name = "daily_protein_g", nullable = false)
    @Builder.Default
    private Integer dailyProteinG = 150;

    @Column(name = "daily_carbs_g", nullable = false)
    @Builder.Default
    private Integer dailyCarbsG = 220;

    @Column(name = "daily_fats_g", nullable = false)
    @Builder.Default
    private Integer dailyFatsG = 65;

    @Column(name = "daily_water_ml", nullable = false)
    @Builder.Default
    private Integer dailyWaterMl = 2500;
}
