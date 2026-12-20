package com.lifelab.create.dto;

import java.time.Instant;
import java.util.UUID;

public record StepResponse(UUID id, int position, String title, String description, boolean done, Instant doneAt, Instant createdAt) {
}
