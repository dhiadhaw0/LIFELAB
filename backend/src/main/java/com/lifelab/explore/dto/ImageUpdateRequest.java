package com.lifelab.explore.dto;

import jakarta.validation.constraints.Size;

/** A full replacement of the editable details: an absent caption is cleared; an absent {@code cover} is unchanged. */
public record ImageUpdateRequest(@Size(max = 200) String caption, Boolean cover) {
}
