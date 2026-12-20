package com.lifelab.explore.dto;

import java.time.Instant;
import java.util.UUID;

/** A photo in the cross-experience gallery, with the experience it belongs to. */
public record GalleryItem(UUID id, String url, String caption, UUID experienceId, String experienceTitle, String location,
        Instant createdAt) {
}
