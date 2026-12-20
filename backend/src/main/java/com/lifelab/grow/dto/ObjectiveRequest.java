package com.lifelab.grow.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.util.UUID;

/**
 * {@code weekStart} may be any day of the week (it is moved back to that week's Monday); absent means the current week on
 * create and "unchanged" on update. An update replaces the title and the goal (an absent {@code goalId} unlinks it);
 * an absent {@code done} is unchanged.
 */
public record ObjectiveRequest(
        @NotBlank @Size(max = 200) String title,
        LocalDate weekStart,
        UUID goalId,
        Boolean done) {
}
