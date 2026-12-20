package com.lifelab.user.dto;

import java.util.UUID;

/**
 * How a person is shown next to something they did in public (a comment, an article): name and picture, and whether
 * there is a public profile to link to. Never an e-mail address.
 */
public record Identity(UUID id, String displayName, String avatarUrl, boolean profilePublic) {
}
