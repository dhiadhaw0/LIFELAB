package com.lifelab.inspire.dto;

import com.lifelab.inspire.model.IdeaStatus;
import jakarta.validation.constraints.NotNull;

public record IdeaStatusRequest(@NotNull IdeaStatus status) {
}
