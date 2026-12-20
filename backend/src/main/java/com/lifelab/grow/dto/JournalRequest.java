package com.lifelab.grow.dto;

import com.lifelab.grow.model.JournalKind;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;

/**
 * Used for both create and update (a full replacement). {@code version} is required on update. An absent
 * {@code entryDate} means today. {@code minutes} only applies to an ACTIVITY and is dropped for the other kinds.
 */
public record JournalRequest(
        @NotNull JournalKind kind,
        @Size(max = 200) String title,
        @NotBlank @Size(max = 20_000) String content,
        LocalDate entryDate,
        @Min(1) @Max(1440) Integer minutes,
        Long version) {
}
