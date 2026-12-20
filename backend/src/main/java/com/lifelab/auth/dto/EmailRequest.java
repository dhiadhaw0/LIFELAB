package com.lifelab.auth.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Used by resend-verification and forgot-password. */
public record EmailRequest(@NotBlank @Email @Size(max = 320) String email) {
}
