package com.lifelab.explore.dto;

import com.lifelab.explore.model.ExperienceKind;
import com.lifelab.explore.model.ExperienceStatus;
import com.lifelab.explore.model.Visibility;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/** List-view representation: no long texts. The cover is the flagged photo, or the first one. */
public record ExperienceSummary(
        UUID id,
        String title,
        ExperienceKind kind,
        ExperienceStatus status,
        String location,
        String category,
        LocalDate startDate,
        LocalDate endDate,
        Integer rating,
        boolean favorite,
        Visibility visibility,
        String coverUrl,
        Instant updatedAt) {
}
