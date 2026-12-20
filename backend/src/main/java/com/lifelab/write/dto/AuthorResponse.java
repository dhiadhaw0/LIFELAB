package com.lifelab.write.dto;

import java.util.UUID;

/** The only author details a reader of a published article sees. */
public record AuthorResponse(UUID id, String displayName, String avatarUrl) {
}
