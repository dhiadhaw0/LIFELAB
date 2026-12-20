package com.lifelab.storage.dto;

import java.util.UUID;

/** Public URL scheme for stored files. Never exposes keys or filesystem paths. */
public final class FileUrls {

    private FileUrls() {
    }

    public static String of(UUID fileId) {
        return fileId == null ? null : "/api/v1/files/" + fileId;
    }
}
