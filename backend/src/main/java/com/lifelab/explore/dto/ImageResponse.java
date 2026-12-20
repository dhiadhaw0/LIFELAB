package com.lifelab.explore.dto;

import java.time.Instant;
import java.util.UUID;

public record ImageResponse(UUID id, String url, String caption, boolean cover, Instant createdAt) {
}
