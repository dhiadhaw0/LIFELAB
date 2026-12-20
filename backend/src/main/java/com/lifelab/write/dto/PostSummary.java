package com.lifelab.write.dto;

import com.lifelab.write.model.PostKind;
import com.lifelab.write.model.PostStatus;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** List-view representation: never carries the full content. */
public record PostSummary(
        UUID id,
        PostKind kind,
        PostStatus status,
        String title,
        String subtitle,
        String excerpt,
        int wordCount,
        int readingMinutes,
        CategoryResponse category,
        List<String> tags,
        String coverUrl,
        Instant createdAt,
        Instant updatedAt,
        Instant publishedAt) {
}
