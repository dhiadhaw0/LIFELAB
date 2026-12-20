package com.lifelab.grow.dto;

import com.lifelab.grow.model.GoalStatus;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public record GoalResponse(
        UUID id,
        String title,
        String description,
        String category,
        GoalStatus status,
        LocalDate targetDate,
        LocalDate achievedOn,
        int progressPercent,
        long version,
        Instant createdAt,
        Instant updatedAt,
        List<MilestoneResponse> milestones) {
}
