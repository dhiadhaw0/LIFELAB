package com.lifelab.common.connect;

import java.time.Instant;
import java.util.UUID;

/**
 * A piece of content that its own module has made public, in the form Connect needs to show it. {@code at} is when it
 * was published (an article) or last changed (an experience, which has no publication date).
 */
public record PublicItem(ContentType type, UUID id, UUID authorId, String title, String summary, String coverUrl, Instant at) {
}
