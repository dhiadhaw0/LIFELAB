-- V3: file storage metadata and profile extensions.
-- The file bytes live in the configured object store (local disk or S3/R2); this table is the
-- authority on who owns a file and who may read it. storage_key is generated server-side and is
-- never derived from user input.

CREATE TABLE stored_files (
    id                UUID         PRIMARY KEY,
    owner_id          UUID         NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    storage_key       VARCHAR(255) NOT NULL,
    original_filename VARCHAR(255),
    content_type      VARCHAR(100) NOT NULL,
    size_bytes        BIGINT       NOT NULL CHECK (size_bytes >= 0),
    width             INTEGER,
    height            INTEGER,
    purpose           VARCHAR(30)  NOT NULL,
    visibility        VARCHAR(10)  NOT NULL DEFAULT 'PRIVATE',
    created_at        TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT uq_stored_files_key UNIQUE (storage_key),
    CONSTRAINT ck_stored_files_purpose CHECK (
        purpose IN ('AVATAR', 'POST_COVER', 'PROJECT_IMAGE', 'EXPERIENCE_IMAGE', 'ATTACHMENT')),
    CONSTRAINT ck_stored_files_visibility CHECK (visibility IN ('PRIVATE', 'PUBLIC'))
);
CREATE INDEX idx_stored_files_owner ON stored_files (owner_id, created_at DESC);

ALTER TABLE user_profiles
    ADD COLUMN avatar_file_id UUID REFERENCES stored_files (id) ON DELETE SET NULL;
