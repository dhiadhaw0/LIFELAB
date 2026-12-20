package com.lifelab.read.dto;

import jakarta.validation.constraints.Size;

/** The URL itself is immutable; save a new link instead. A null {@code read} leaves the flag unchanged. */
public record LinkUpdateRequest(
        @Size(max = 200) String title,
        @Size(max = 1000) String note,
        Boolean read) {
}
