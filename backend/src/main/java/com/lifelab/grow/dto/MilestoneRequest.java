package com.lifelab.grow.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** An absent {@code done} means "unchanged" on update and "not done" on create. */
public record MilestoneRequest(@NotBlank @Size(max = 200) String title, Boolean done) {
}
