package com.lifelab.read.dto;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record ReadingListDetail(UUID id, String name, String description, long bookCount, List<BookSummary> books,
        Instant createdAt, Instant updatedAt) {
}
