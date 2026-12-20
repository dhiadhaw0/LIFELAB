package com.lifelab.create.dto;

import com.lifelab.create.model.Difficulty;
import com.lifelab.create.model.ProjectStatus;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/** List-view representation: no long texts, but how many steps there are and how many are done. */
public record ProjectSummary(
        UUID id,
        String title,
        String category,
        ProjectStatus status,
        Difficulty difficulty,
        int progressPercent,
        String coverUrl,
        LocalDate startDate,
        LocalDate targetDate,
        LocalDate completedOn,
        long stepCount,
        long stepsDone,
        Instant updatedAt) {
}
