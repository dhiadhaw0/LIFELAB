package com.lifelab.storage.service;

import java.io.InputStream;

/**
 * Byte store for uploaded files. Implementations only ever see server-generated keys (see
 * {@link StorageKeys}), never user-supplied paths, and never expose filesystem paths to callers.
 */
public interface FileStorage {

    void put(String key, byte[] content, String contentType);

    /** @throws ObjectNotFoundException when no object exists under {@code key} */
    InputStream open(String key);

    /** Idempotent: deleting a missing object is not an error. */
    void delete(String key);
}
