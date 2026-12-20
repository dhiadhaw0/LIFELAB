package com.lifelab.journey.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;

/** Used for both create and update (a full replacement: an absent note is cleared). {@code version} is required on update. */
public record LifeMomentRequest(
        @NotBlank @Size(max = 200) String title,
        @Size(max = 2000) String note,
        @NotNull LocalDate date,
        Long version) {
}
