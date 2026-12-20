package com.lifelab.user.dto;

import jakarta.validation.constraints.NotNull;

public record ProfileVisibilityRequest(@NotNull Boolean publicProfile) {
}
