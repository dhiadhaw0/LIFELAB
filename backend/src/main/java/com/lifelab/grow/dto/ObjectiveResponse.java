package com.lifelab.grow.dto;

import java.time.LocalDate;
import java.util.UUID;

public record ObjectiveResponse(UUID id, LocalDate weekStart, String title, boolean done, UUID goalId, String goalTitle) {
}
