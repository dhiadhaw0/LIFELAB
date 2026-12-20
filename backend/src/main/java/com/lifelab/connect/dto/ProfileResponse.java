package com.lifelab.connect.dto;

import java.time.Instant;
import java.util.UUID;

/**
 * A public profile. The follower count includes people who keep their own profile private; they are counted but never
 * listed.
 */
public record ProfileResponse(
        UUID id,
        String displayName,
        String bio,
        String avatarUrl,
        Instant memberSince,
        long followers,
        long following,
        long publicItems,
        boolean me,
        boolean followedByMe) {
}
