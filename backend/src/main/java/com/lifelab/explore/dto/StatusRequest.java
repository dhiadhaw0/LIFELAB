package com.lifelab.explore.dto;

import com.lifelab.explore.model.ExperienceStatus;
import jakarta.validation.constraints.NotNull;

public record StatusRequest(@NotNull ExperienceStatus status) {
}
