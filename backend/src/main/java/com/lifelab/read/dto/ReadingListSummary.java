package com.lifelab.read.dto;

import java.time.Instant;
import java.util.UUID;

public record ReadingListSummary(UUID id, String name, String description, long bookCount, Instant createdAt, Instant updatedAt) {
}
