package com.lifelab.create.dto;

import com.lifelab.create.model.ProjectStatus;
import jakarta.validation.constraints.NotNull;

public record StatusRequest(@NotNull ProjectStatus status) {
}
