package com.lifelab.common.search;

import java.time.Instant;
import java.util.UUID;

/**
 * One thing found by a search. {@code parentId} is set when the thing is opened through another (a note or a quote is read
 * on its book's page). {@code snippet} is plain text around the match; the client highlights the terms.
 */
public record SearchHit(
        SearchKind kind,
        UUID id,
        UUID parentId,
        String title,
        String snippet,
        Instant at,
        boolean titleMatch) {
}
