package com.lifelab.connect.dto;

import com.lifelab.common.connect.ContentType;
import jakarta.validation.constraints.NotNull;
import java.util.UUID;

public record TargetRequest(@NotNull ContentType targetType, @NotNull UUID targetId) {
}
