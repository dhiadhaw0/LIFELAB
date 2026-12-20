package com.lifelab.inspire.dto;

import com.lifelab.inspire.model.IdeaArea;
import com.lifelab.inspire.model.IdeaStatus;
import java.time.Instant;
import java.util.UUID;

public record IdeaResponse(
        UUID id,
        String title,
        String note,
        IdeaArea area,
        IdeaStatus status,
        boolean pinned,
        long version,
        Instant createdAt,
        Instant updatedAt) {
}
