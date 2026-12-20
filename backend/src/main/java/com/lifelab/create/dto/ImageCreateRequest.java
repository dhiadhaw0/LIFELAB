package com.lifelab.create.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.UUID;

/** Attaches a file the caller uploaded with purpose PROJECT_IMAGE to the project's gallery. */
public record ImageCreateRequest(
        @NotNull UUID fileId,
        @Size(max = 200) String caption,
        UUID stepId,
        Boolean finalPhoto) {
}
