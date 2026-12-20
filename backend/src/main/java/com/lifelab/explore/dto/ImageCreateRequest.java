package com.lifelab.explore.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.UUID;

/** Attaches a file the caller uploaded with purpose EXPERIENCE_IMAGE. */
public record ImageCreateRequest(@NotNull UUID fileId, @Size(max = 200) String caption, Boolean cover) {
}
