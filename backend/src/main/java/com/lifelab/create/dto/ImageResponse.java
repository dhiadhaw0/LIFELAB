package com.lifelab.create.dto;

import java.time.Instant;
import java.util.UUID;

public record ImageResponse(UUID id, String url, String caption, UUID stepId, boolean finalPhoto, Instant createdAt) {
}
