package com.workoutplanner.notification.entity;

import com.workoutplanner.auth.entity.User;
import com.workoutplanner.common.entity.BaseEntity;
import com.workoutplanner.notification.enums.ReminderChannel;
import com.workoutplanner.schedule.entity.ScheduledWorkout;
import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;

@Entity
@Table(name = "workout_reminders")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class WorkoutReminder extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "scheduled_workout_id")
    private ScheduledWorkout scheduledWorkout;

    @Column(length = 140)
    private String title;

    @Column(name = "reminder_time", length = 20)
    private String reminderTime;

    @Column(name = "remind_before_minutes", nullable = false)
    @Builder.Default
    private Integer remindBeforeMinutes = 30;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    @Builder.Default
    private ReminderChannel channel = ReminderChannel.IN_APP;

    @Column(name = "is_enabled", nullable = false)
    @Builder.Default
    private boolean enabled = true;

    @Column(name = "last_triggered_at")
    private Instant lastTriggeredAt;
}
