package com.lifelab.grow.dto;

import com.lifelab.grow.model.GoalStatus;
import jakarta.validation.constraints.NotNull;

public record GoalStatusRequest(@NotNull GoalStatus status) {
}
