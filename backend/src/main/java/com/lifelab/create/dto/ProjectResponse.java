package com.lifelab.create.dto;

import com.lifelab.create.model.Difficulty;
import com.lifelab.create.model.ProjectStatus;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/** Full representation, with steps, materials and images. {@code version} must be echoed back on update. */
public record ProjectResponse(
        UUID id,
        String title,
        String description,
        String category,
        ProjectStatus status,
        Difficulty difficulty,
        int progressPercent,
        LocalDate startDate,
        LocalDate targetDate,
        LocalDate completedOn,
        BigDecimal estimatedBudget,
        String budgetCurrency,
        BigDecimal materialsCost,
        String notes,
        String finalResult,
        String coverUrl,
        long version,
        Instant createdAt,
        Instant updatedAt,
        List<StepResponse> steps,
        List<MaterialResponse> materials,
        List<ImageResponse> images) {
}
