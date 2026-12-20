package com.lifelab.create.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** {@code done} is optional: absent means "unchanged" (false on create). */
public record StepRequest(
        @NotBlank @Size(max = 200) String title,
        @Size(max = 5_000) String description,
        Boolean done) {
}
