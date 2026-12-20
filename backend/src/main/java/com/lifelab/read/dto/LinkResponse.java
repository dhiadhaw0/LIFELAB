package com.lifelab.read.dto;

import java.time.Instant;
import java.util.UUID;

public record LinkResponse(UUID id, String url, String host, String title, String note, boolean read, Instant readAt, Instant createdAt) {
}
