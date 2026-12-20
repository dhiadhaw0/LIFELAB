package com.lifelab.user.dto;

import java.time.Instant;
import java.util.Set;
import java.util.UUID;

/** The signed-in user as seen by the client. Never includes the password hash. */
public record UserResponse(
        UUID id,
        String email,
        String displayName,
        String bio,
        String avatarUrl,
        boolean publicProfile,
        boolean emailVerified,
        Set<String> roles,
        Instant createdAt) {
}
