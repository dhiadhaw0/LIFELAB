package com.lifelab.read.dto;

import jakarta.validation.constraints.NotNull;
import java.util.UUID;

public record BookIdRequest(@NotNull UUID bookId) {
}
