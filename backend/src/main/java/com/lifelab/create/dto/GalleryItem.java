package com.lifelab.create.dto;

import java.time.Instant;
import java.util.UUID;

/** A photo in the cross-project gallery, with the project it belongs to. */
public record GalleryItem(UUID id, String url, String caption, boolean finalPhoto, UUID projectId, String projectTitle,
        UUID stepId, Instant createdAt) {
}
