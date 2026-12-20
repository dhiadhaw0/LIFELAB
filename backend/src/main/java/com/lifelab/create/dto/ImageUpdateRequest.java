package com.lifelab.create.dto;

import jakarta.validation.constraints.Size;
import java.util.UUID;

/** A full replacement of the editable details: an absent caption or step clears it. */
public record ImageUpdateRequest(@Size(max = 200) String caption, UUID stepId, Boolean finalPhoto) {
}
