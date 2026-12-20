package com.lifelab.grow.dto;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/**
 * {@code weekCount} is the days done in the current week (Monday to Sunday) against {@code targetPerWeek}.
 * {@code currentStreak} counts consecutive days done up to today, or up to yesterday while today is still open, so an
 * unticked today never reads as a broken streak. {@code doneDates} are the days done in the last 14 days.
 */
public record HabitResponse(
        UUID id,
        String name,
        String description,
        int targetPerWeek,
        boolean archived,
        long version,
        Instant createdAt,
        boolean doneToday,
        int weekCount,
        int currentStreak,
        int last30Count,
        List<LocalDate> doneDates) {
}
