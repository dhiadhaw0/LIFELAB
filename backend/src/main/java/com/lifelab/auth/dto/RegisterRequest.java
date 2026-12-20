package com.lifelab.auth.dto;

import com.lifelab.auth.validation.ValidPassword;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RegisterRequest(
        @NotBlank @Email @Size(max = 320) String email,
        @ValidPassword String password,
        @NotBlank @Size(min = 2, max = 80) String displayName) {
}
