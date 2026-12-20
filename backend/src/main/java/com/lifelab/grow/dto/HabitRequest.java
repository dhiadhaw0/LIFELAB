package com.lifelab.grow.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Used for both create and update. {@code version} is required on update. An absent {@code targetPerWeek} means
 * every day (7) on create and "unchanged" on update; an absent {@code archived} means "unchanged" (active on create).
 * The description is replaced: absent clears it.
 */
public record HabitRequest(
        @NotBlank @Size(max = 120) String name,
        @Size(max = 500) String description,
        @Min(1) @Max(7) Integer targetPerWeek,
        Boolean archived,
        Long version) {
}
