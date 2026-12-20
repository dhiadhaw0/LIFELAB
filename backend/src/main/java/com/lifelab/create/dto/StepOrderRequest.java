package com.lifelab.create.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.UUID;

/** The complete list of steps in the desired order. It must contain exactly the project's steps. */
public record StepOrderRequest(@NotNull @Size(max = 200) List<UUID> stepIds) {
}
