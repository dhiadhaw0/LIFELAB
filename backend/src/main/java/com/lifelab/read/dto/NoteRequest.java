package com.lifelab.read.dto;

import com.lifelab.read.model.NoteType;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record NoteRequest(
        @NotNull NoteType type,
        @NotBlank @Size(max = 5000) String content,
        @Min(1) @Max(100_000) Integer page) {
}
