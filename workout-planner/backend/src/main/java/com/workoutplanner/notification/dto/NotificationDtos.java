package com.workoutplanner.notification.dto;

import com.workoutplanner.notification.enums.NotificationType;
import com.workoutplanner.notification.enums.ReminderChannel;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import java.time.Instant;

public final class NotificationDtos {
    private NotificationDtos() {
    }

    public record ReminderRequest(
            Long scheduledWorkoutId,
            @NotNull @Min(5) @Max(1440) Integer remindBeforeMinutes,
            ReminderChannel channel,
            Boolean enabled
    ) {}

    public record ReminderResponse(
            Long id,
            Long scheduledWorkoutId,
            String scheduledTitle,
            Integer remindBeforeMinutes,
            ReminderChannel channel,
            boolean enabled,
            Instant lastTriggeredAt
    ) {}

    public record NotificationResponse(
            Long id,
            NotificationType type,
            String title,
            String message,
            String actionUrl,
            boolean read,
            Instant readAt,
            Instant createdAt
    ) {}

    public record UnreadCountResponse(long unreadCount) {}
}
