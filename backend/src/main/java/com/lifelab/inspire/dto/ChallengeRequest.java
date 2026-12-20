package com.lifelab.inspire.dto;

import com.lifelab.inspire.model.IdeaArea;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;

/**
 * Starts a challenge. With a {@code catalogKey} the title, description, area and length come from the catalogue (a given
 * {@code title} still wins). Otherwise {@code title} and {@code totalDays} (3 to 60) are required. {@code today} is the
 * caller's own calendar day; {@code startDate} defaults to it and may be up to 30 days either side.
 */
public record ChallengeRequest(
        @Size(max = 40) String catalogKey,
        @Size(max = 200) String title,
        @Size(max = 2000) String description,
        IdeaArea area,
        @Min(3) @Max(60) Integer totalDays,
        LocalDate startDate,
        LocalDate today) {
}
