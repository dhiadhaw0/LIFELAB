package com.lifelab.storage.service;

import com.lifelab.storage.model.FilePurpose;
import java.util.Locale;
import java.util.UUID;
import java.util.regex.Pattern;

/** Keys are {@code <purpose>/<uuid>.<ext>}, generated here, so no user input ever reaches a path or object key. */
public final class StorageKeys {

    private static final Pattern VALID = Pattern.compile("^[a-z_]{3,20}/[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}\\.[a-z0-9]{2,5}$");

    private StorageKeys() {
    }

    public static String generate(FilePurpose purpose, UUID id, String extension) {
        return purpose.name().toLowerCase(Locale.ROOT) + "/" + id + "." + extension;
    }

    /** Defence in depth: storage implementations refuse anything that is not a generated key. */
    public static String requireValid(String key) {
        if (key == null || !VALID.matcher(key).matches()) {
            throw new IllegalArgumentException("Invalid storage key");
        }
        return key;
    }
}
