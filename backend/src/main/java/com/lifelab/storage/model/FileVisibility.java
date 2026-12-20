package com.lifelab.storage.model;

public enum FileVisibility {
    /** Readable by the owner only. The default. */
    PRIVATE,
    /** Readable by anyone who has the (unguessable) URL, e.g. an avatar or a published article cover. */
    PUBLIC
}
