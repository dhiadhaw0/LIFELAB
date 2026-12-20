package com.lifelab.connect.dto;

import com.lifelab.user.dto.Identity;
import java.time.Instant;
import java.util.UUID;

/** {@code mine}: written by the caller. {@code canDelete}: the caller wrote it or owns the content it is on. */
public record CommentResponse(UUID id, Identity author, String body, Instant createdAt, boolean mine, boolean canDelete) {
}
