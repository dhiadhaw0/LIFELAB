package com.lifelab.read.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Saving a link. The URL is validated and normalised by the service; LIFELAB never fetches it. */
public record LinkRequest(
        @NotBlank @Size(max = 2048) String url,
        @Size(max = 200) String title,
        @Size(max = 1000) String note) {
}
