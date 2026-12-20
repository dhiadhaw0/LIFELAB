package com.lifelab.read.dto;

import com.lifelab.read.model.NoteType;
import java.time.Instant;
import java.util.UUID;

public record NoteResponse(UUID id, UUID bookId, NoteType type, String content, Integer page, Instant createdAt, Instant updatedAt) {
}
