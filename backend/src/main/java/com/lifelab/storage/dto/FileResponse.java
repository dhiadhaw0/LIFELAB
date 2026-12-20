package com.lifelab.storage.dto;

import com.lifelab.storage.model.FilePurpose;
import com.lifelab.storage.model.FileVisibility;
import java.time.Instant;
import java.util.UUID;

public record FileResponse(
        UUID id,
        String url,
        String contentType,
        long sizeBytes,
        Integer width,
        Integer height,
        FilePurpose purpose,
        FileVisibility visibility,
        Instant createdAt) {
}
