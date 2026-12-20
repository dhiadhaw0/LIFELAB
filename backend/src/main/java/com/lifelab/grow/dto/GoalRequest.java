package com.lifelab.grow.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;

/**
 * Used for both create and update (a full replacement: optional text and dates that are absent are cleared).
 * {@code version} is required on update. {@code progressPercent} is a hand-set figure that only counts while the goal
 * has no milestones; an absent value means 0 on create and "unchanged" on update, so the figure the server computes
 * from the steps is never written back by mistake. The status has its own endpoint.
 */
public record GoalRequest(
        @NotBlank @Size(max = 200) String title,
        @Size(max = 5_000) String description,
        @Size(max = 60) String category,
        LocalDate targetDate,
        @Min(0) @Max(100) Integer progressPercent,
        Long version) {
}
