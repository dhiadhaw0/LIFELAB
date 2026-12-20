package com.lifelab.write.dto;

import com.lifelab.write.model.PostKind;
import com.lifelab.write.model.PostStatus;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Full representation. {@code version} must be echoed back on update (optimistic locking).
 * {@code mine} lets the client show editing controls without comparing ids.
 */
public record PostResponse(
        UUID id,
        PostKind kind,
        PostStatus status,
        String title,
        String subtitle,
        String content,
        String excerpt,
        int wordCount,
        int readingMinutes,
        CategoryResponse category,
        List<String> tags,
        String coverUrl,
        AuthorResponse author,
        boolean mine,
        long version,
        Instant createdAt,
        Instant updatedAt,
        Instant publishedAt) {
}
