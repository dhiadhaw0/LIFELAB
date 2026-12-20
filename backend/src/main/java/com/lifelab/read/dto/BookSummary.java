package com.lifelab.read.dto;

import com.lifelab.read.model.BookStatus;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/** List-view representation: no review text. {@code progressPercent} is null while the page count is unknown. */
public record BookSummary(
        UUID id,
        String title,
        String author,
        String category,
        BookStatus status,
        int currentPage,
        Integer totalPages,
        Integer progressPercent,
        Integer rating,
        String coverUrl,
        LocalDate startedOn,
        LocalDate finishedOn,
        Instant updatedAt) {
}
