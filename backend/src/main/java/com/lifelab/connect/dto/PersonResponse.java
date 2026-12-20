package com.lifelab.connect.dto;

import java.util.UUID;

/** Someone with a public profile, in a list. */
public record PersonResponse(UUID id, String displayName, String bio, String avatarUrl, boolean following, boolean me) {
}
