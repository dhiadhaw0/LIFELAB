package com.lifelab.read.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.UUID;

/** The complete list of books in the desired order. It must contain exactly the books already in the list. */
public record BookOrderRequest(@NotNull @Size(max = 200) List<UUID> bookIds) {
}
