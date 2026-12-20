package com.lifelab.grow.dto;

import com.lifelab.grow.model.GoalStatus;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/** {@code progressPercent} is already worked out: from the milestones when there are any, 100 once achieved. */
public record GoalSummary(
        UUID id,
        String title,
        String category,
        GoalStatus status,
        LocalDate targetDate,
        LocalDate achievedOn,
        int progressPercent,
        int milestoneCount,
        int milestonesDone,
        Instant updatedAt) {
}
