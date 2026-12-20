package com.lifelab.grow.dto;

import java.time.Instant;
import java.util.UUID;

public record MilestoneResponse(UUID id, int position, String title, boolean done, Instant doneAt) {
}
