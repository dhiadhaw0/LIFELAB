package com.lifelab.create.dto;

import com.lifelab.create.model.Difficulty;
import com.lifelab.create.model.ProjectStatus;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

/**
 * Used for both create and update (a full replacement: optional fields that are absent are cleared).
 * {@code version} is required on update. Absent {@code status} means PLANNED on create and "unchanged" on update;
 * {@code progressPercent} only matters for a started project without steps (otherwise it follows the steps), and
 * {@code completedOn} only for a completed one (today when absent).
 */
public record ProjectRequest(
        @NotBlank @Size(max = 200) String title,
        @Size(max = 10_000) String description,
        @Size(max = 60) String category,
        ProjectStatus status,
        Difficulty difficulty,
        @Min(0) @Max(100) Integer progressPercent,
        LocalDate startDate,
        LocalDate targetDate,
        LocalDate completedOn,
        @DecimalMin("0") @DecimalMax("99999999.99") BigDecimal estimatedBudget,
        @Pattern(regexp = "^[A-Za-z]{3}$", message = "must be a 3-letter currency code") String budgetCurrency,
        @Size(max = 10_000) String notes,
        @Size(max = 10_000) String finalResult,
        UUID coverFileId,
        Long version) {
}
