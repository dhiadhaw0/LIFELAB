package com.lifelab.explore.dto;

import java.util.UUID;

/** The only author details a reader of a public experience sees. */
public record AuthorResponse(UUID id, String displayName, String avatarUrl) {
}
