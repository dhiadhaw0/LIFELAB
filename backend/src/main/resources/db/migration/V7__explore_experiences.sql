-- V7: the EXPLORE module: travel and experience journal, trip planning, wishlist, photos.

CREATE TABLE experiences (
    id          UUID          PRIMARY KEY,
    owner_id    UUID          NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    title       VARCHAR(200)  NOT NULL,
    kind        VARCHAR(8)    NOT NULL DEFAULT 'PLACE',
    status      VARCHAR(8)    NOT NULL DEFAULT 'WISHLIST',
    description TEXT,
    tips        TEXT,
    location    VARCHAR(200),
    category    VARCHAR(60),
    latitude    NUMERIC(9, 6),
    longitude   NUMERIC(9, 6),
    start_date  DATE,
    end_date    DATE,
    rating      SMALLINT,
    favorite    BOOLEAN       NOT NULL DEFAULT FALSE,
    visibility  VARCHAR(7)    NOT NULL DEFAULT 'PRIVATE',
    version     BIGINT        NOT NULL DEFAULT 0,
    created_at  TIMESTAMPTZ   NOT NULL DEFAULT now(),
    updated_at  TIMESTAMPTZ   NOT NULL DEFAULT now(),
    CONSTRAINT ck_experiences_title_not_blank CHECK (length(btrim(title)) > 0),
    CONSTRAINT ck_experiences_kind CHECK (kind IN ('PLACE', 'ACTIVITY', 'TRIP')),
    CONSTRAINT ck_experiences_status CHECK (status IN ('WISHLIST', 'PLANNED', 'DONE')),
    CONSTRAINT ck_experiences_visibility CHECK (visibility IN ('PRIVATE', 'PUBLIC')),
    CONSTRAINT ck_experiences_rating CHECK (rating IS NULL OR (rating BETWEEN 1 AND 5 AND status = 'DONE')),
    CONSTRAINT ck_experiences_coordinates CHECK ((latitude IS NULL) = (longitude IS NULL)),
    CONSTRAINT ck_experiences_latitude CHECK (latitude IS NULL OR latitude BETWEEN -90 AND 90),
    CONSTRAINT ck_experiences_longitude CHECK (longitude IS NULL OR longitude BETWEEN -180 AND 180),
    CONSTRAINT ck_experiences_dates_ordered CHECK (start_date IS NULL OR end_date IS NULL OR end_date >= start_date),
    CONSTRAINT ck_experiences_end_needs_start CHECK (end_date IS NULL OR start_date IS NOT NULL)
);
CREATE INDEX idx_experiences_owner_updated ON experiences (owner_id, updated_at DESC);
CREATE INDEX idx_experiences_owner_status ON experiences (owner_id, status);
CREATE INDEX idx_experiences_public ON experiences (id) WHERE visibility = 'PUBLIC';
CREATE TRIGGER trg_experiences_updated_at BEFORE UPDATE ON experiences
    FOR EACH ROW EXECUTE FUNCTION set_updated_at();

-- A photo of the experience. At most one photo per experience is flagged as its cover; without one, the first photo is used.
CREATE TABLE experience_images (
    id            UUID         PRIMARY KEY,
    experience_id UUID         NOT NULL REFERENCES experiences (id) ON DELETE CASCADE,
    owner_id      UUID         NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    file_id       UUID         NOT NULL REFERENCES stored_files (id) ON DELETE CASCADE,
    caption       VARCHAR(200),
    is_cover      BOOLEAN      NOT NULL DEFAULT FALSE,
    created_at    TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at    TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT uq_experience_images_file UNIQUE (file_id)
);
CREATE UNIQUE INDEX uq_experience_images_cover ON experience_images (experience_id) WHERE is_cover;
CREATE INDEX idx_experience_images_experience ON experience_images (experience_id, created_at);
CREATE INDEX idx_experience_images_owner_created ON experience_images (owner_id, created_at DESC);
CREATE TRIGGER trg_experience_images_updated_at BEFORE UPDATE ON experience_images
    FOR EACH ROW EXECUTE FUNCTION set_updated_at();
