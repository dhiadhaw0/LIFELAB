package com.lifelab.grow.dto;

import com.lifelab.grow.model.JournalKind;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

public record JournalResponse(
        UUID id,
        JournalKind kind,
        String title,
        String content,
        LocalDate entryDate,
        Integer minutes,
        long version,
        Instant createdAt,
        Instant updatedAt) {
}
