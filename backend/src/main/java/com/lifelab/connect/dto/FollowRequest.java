package com.lifelab.connect.dto;

import jakarta.validation.constraints.NotNull;
import java.util.UUID;

public record FollowRequest(@NotNull UUID userId) {
}
