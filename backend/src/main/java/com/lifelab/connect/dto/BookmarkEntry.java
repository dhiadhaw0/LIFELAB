package com.lifelab.connect.dto;

import com.lifelab.common.connect.ContentType;
import java.time.Instant;
import java.util.UUID;

/** A saved item. {@code card} is absent when it is no longer public; the bookmark can then only be removed. */
public record BookmarkEntry(ContentType type, UUID id, boolean available, ContentCard card, Instant savedAt) {
}
