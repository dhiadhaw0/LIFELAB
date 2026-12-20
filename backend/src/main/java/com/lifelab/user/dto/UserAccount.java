package com.lifelab.user.dto;

import java.time.Instant;
import java.util.Set;
import java.util.UUID;

/**
 * Read model other modules (auth) use instead of the {@code User} entity, so persistence details
 * stay private to the user module.
 */
public record UserAccount(
        UUID id,
        String email,
        String passwordHash,
        boolean emailVerified,
        boolean enabled,
        Set<String> roles,
        String displayName,
        String bio,
        UUID avatarFileId,
        boolean publicProfile,
        Instant createdAt) {
}
