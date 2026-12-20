package com.lifelab.grow.dto;

import java.time.LocalDate;
import java.util.List;

public record WeekObjectives(LocalDate weekStart, LocalDate weekEnd, int done, int total, List<ObjectiveResponse> items) {
}
