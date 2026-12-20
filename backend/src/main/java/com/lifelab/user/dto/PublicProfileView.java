package com.lifelab.user.dto;

import java.time.Instant;
import java.util.UUID;

/** What anyone may see of a person who made their profile public. Never an e-mail address. */
public record PublicProfileView(UUID id, String displayName, String bio, String avatarUrl, Instant memberSince) {
}
