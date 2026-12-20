package com.lifelab.explore.dto;

import com.lifelab.explore.model.ExperienceKind;
import com.lifelab.explore.model.ExperienceStatus;
import com.lifelab.explore.model.Visibility;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/**
 * Full representation, with photos. {@code version} must be echoed back on update. {@code mine} tells the page whether
 * to offer editing; an anonymous or other reader only ever receives PUBLIC experiences.
 */
public record ExperienceResponse(
        UUID id,
        String title,
        ExperienceKind kind,
        ExperienceStatus status,
        String description,
        String tips,
        String location,
        String category,
        BigDecimal latitude,
        BigDecimal longitude,
        LocalDate startDate,
        LocalDate endDate,
        Integer rating,
        boolean favorite,
        Visibility visibility,
        String coverUrl,
        long version,
        Instant createdAt,
        Instant updatedAt,
        List<ImageResponse> images,
        AuthorResponse author,
        boolean mine) {
}
