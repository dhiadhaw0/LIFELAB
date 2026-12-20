package com.lifelab.search.dto;

import com.lifelab.common.search.SearchKind;
import java.time.Instant;
import java.util.UUID;

/** {@code id} opens the item; for a note or a quote, {@code parentId} is the book it is read in. Never another person's. */
public record SearchResult(
        SearchKind.Module module,
        SearchKind kind,
        UUID id,
        UUID parentId,
        String title,
        String snippet,
        Instant updatedAt,
        boolean titleMatch) {
}
