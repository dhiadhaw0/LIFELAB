package com.lifelab.inspire.dto;

import jakarta.validation.constraints.NotNull;

public record IdeaPinRequest(@NotNull Boolean pinned) {
}
