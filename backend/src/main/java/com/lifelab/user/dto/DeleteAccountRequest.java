package com.lifelab.user.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Deleting an account is irreversible, so the current password must be re-entered. */
public record DeleteAccountRequest(@NotBlank @Size(max = 200) String password) {
}
