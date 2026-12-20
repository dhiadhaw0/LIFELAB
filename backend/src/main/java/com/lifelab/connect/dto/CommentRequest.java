package com.lifelab.connect.dto;

import com.lifelab.common.connect.ContentType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.UUID;

public record CommentRequest(@NotNull ContentType targetType, @NotNull UUID targetId, @NotBlank @Size(max = 1000) String body) {
}
