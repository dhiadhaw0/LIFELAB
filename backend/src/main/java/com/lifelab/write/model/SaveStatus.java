package com.lifelab.write.model;

/** The statuses a client may set directly when saving. Publishing has its own endpoint and rules. */
public enum SaveStatus {
    DRAFT, PRIVATE;

    public PostStatus toPostStatus() {
        return this == DRAFT ? PostStatus.DRAFT : PostStatus.PRIVATE;
    }
}
