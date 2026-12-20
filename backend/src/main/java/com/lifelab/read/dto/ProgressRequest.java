package com.lifelab.read.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record ProgressRequest(@NotNull @Min(0) @Max(100_000) Integer currentPage) {
}
