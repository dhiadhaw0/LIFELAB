package com.lifelab.read.dto;

import com.lifelab.read.model.BookStatus;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.util.UUID;

/**
 * Used for both create and update (a full replacement). {@code version} is required on update and ignored on
 * create. A missing {@code status} means PLANNED on create and "unchanged" on update. Dates are optional:
 * LIFELAB fills in today's date when a book starts or finishes. Pages read are changed through the progress endpoint.
 */
public record BookRequest(
        @NotBlank @Size(max = 200) String title,
        @Size(max = 200) String author,
        @Size(max = 60) String category,
        @Min(1) @Max(100_000) Integer totalPages,
        BookStatus status,
        @Min(1) @Max(5) Integer rating,
        @Size(max = 10_000) String review,
        LocalDate startedOn,
        LocalDate finishedOn,
        UUID coverFileId,
        Long version) {
}
