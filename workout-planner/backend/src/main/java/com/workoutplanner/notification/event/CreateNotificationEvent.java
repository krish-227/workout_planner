package com.workoutplanner.notification.event;

import com.workoutplanner.notification.enums.NotificationType;

public record CreateNotificationEvent(
        Long userId,
        NotificationType type,
        String title,
        String message,
        String actionUrl
) {}
