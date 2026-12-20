package com.workoutplanner.user.event;

import java.math.BigDecimal;

public record BodyWeightUpdatedEvent(Long userId, BigDecimal weightKg) {
}
