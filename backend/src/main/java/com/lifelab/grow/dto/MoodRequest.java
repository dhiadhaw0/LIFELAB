package com.lifelab.grow.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** The day's check-in, 1 (a tough day) to 5 (a great one). The check-in is replaced as a whole: absent energy or note clears it. */
public record MoodRequest(
        @NotNull @Min(1) @Max(5) Integer mood,
        @Min(1) @Max(5) Integer energy,
        @Size(max = 2_000) String note) {
}
