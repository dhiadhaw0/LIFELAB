package com.lifelab.auth.dto;

import com.lifelab.auth.validation.ValidPassword;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ChangePasswordRequest(@NotBlank @Size(max = 200) String currentPassword, @ValidPassword String newPassword) {
}
