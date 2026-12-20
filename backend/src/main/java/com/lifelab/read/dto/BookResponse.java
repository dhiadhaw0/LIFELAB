package com.lifelab.read.dto;

import com.lifelab.read.model.BookStatus;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/** Full representation. {@code version} must be echoed back on update (optimistic locking). */
public record BookResponse(
        UUID id,
        String title,
        String author,
        String category,
        BookStatus status,
        int currentPage,
        Integer totalPages,
        Integer progressPercent,
        Integer rating,
        String review,
        String coverUrl,
        LocalDate startedOn,
        LocalDate finishedOn,
        long version,
        Instant createdAt,
        Instant updatedAt) {
}
