-- V5: the READ module: books, notes and quotations, reading progress history, saved links, reading lists.

ALTER TABLE stored_files DROP CONSTRAINT ck_stored_files_purpose;
ALTER TABLE stored_files ADD CONSTRAINT ck_stored_files_purpose CHECK (
    purpose IN ('AVATAR', 'POST_COVER', 'BOOK_COVER', 'PROJECT_IMAGE', 'EXPERIENCE_IMAGE', 'ATTACHMENT'));

CREATE TABLE books (
    id            UUID         PRIMARY KEY,
    owner_id      UUID         NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    title         VARCHAR(200) NOT NULL,
    author        VARCHAR(200),
    category      VARCHAR(60),
    total_pages   INTEGER,
    current_page  INTEGER      NOT NULL DEFAULT 0,
    status        VARCHAR(10)  NOT NULL DEFAULT 'PLANNED',
    rating        SMALLINT,
    review        TEXT,
    started_on    DATE,
    finished_on   DATE,
    cover_file_id UUID         REFERENCES stored_files (id) ON DELETE SET NULL,
    version       BIGINT       NOT NULL DEFAULT 0,
    created_at    TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at    TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT ck_books_title_not_blank CHECK (length(btrim(title)) > 0),
    CONSTRAINT ck_books_status CHECK (status IN ('PLANNED', 'READING', 'COMPLETED')),
    CONSTRAINT ck_books_total_pages CHECK (total_pages IS NULL OR total_pages > 0),
    CONSTRAINT ck_books_rating CHECK (rating IS NULL OR rating BETWEEN 1 AND 5),
    CONSTRAINT ck_books_page_within_total CHECK (current_page >= 0 AND (total_pages IS NULL OR current_page <= total_pages)),
    CONSTRAINT ck_books_planned_is_unstarted CHECK (status <> 'PLANNED' OR current_page = 0),
    CONSTRAINT ck_books_completed_has_date CHECK (status <> 'COMPLETED' OR finished_on IS NOT NULL),
    CONSTRAINT ck_books_dates_ordered CHECK (started_on IS NULL OR finished_on IS NULL OR finished_on >= started_on),
    CONSTRAINT uq_books_cover UNIQUE (cover_file_id)
);
CREATE INDEX idx_books_owner_updated ON books (owner_id, updated_at DESC);
CREATE INDEX idx_books_owner_status ON books (owner_id, status);
CREATE TRIGGER trg_books_updated_at BEFORE UPDATE ON books
    FOR EACH ROW EXECUTE FUNCTION set_updated_at();

CREATE TABLE reading_notes (
    id         UUID        PRIMARY KEY,
    book_id    UUID        NOT NULL REFERENCES books (id) ON DELETE CASCADE,
    owner_id   UUID        NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    type       VARCHAR(5)  NOT NULL,
    content    TEXT        NOT NULL,
    page       INTEGER,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT ck_reading_notes_type CHECK (type IN ('NOTE', 'QUOTE')),
    CONSTRAINT ck_reading_notes_content CHECK (length(btrim(content)) > 0),
    CONSTRAINT ck_reading_notes_page CHECK (page IS NULL OR page > 0)
);
CREATE INDEX idx_reading_notes_book ON reading_notes (book_id, created_at DESC);
CREATE INDEX idx_reading_notes_owner ON reading_notes (owner_id);
CREATE TRIGGER trg_reading_notes_updated_at BEFORE UPDATE ON reading_notes
    FOR EACH ROW EXECUTE FUNCTION set_updated_at();

-- Append-only log of progress updates; "pages read this month" is a sum of delta over a time window.
CREATE TABLE reading_progress (
    id          UUID        PRIMARY KEY,
    book_id     UUID        NOT NULL REFERENCES books (id) ON DELETE CASCADE,
    owner_id    UUID        NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    page        INTEGER     NOT NULL CHECK (page >= 0),
    delta       INTEGER     NOT NULL,
    recorded_at TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX idx_reading_progress_owner_time ON reading_progress (owner_id, recorded_at DESC);
CREATE INDEX idx_reading_progress_book ON reading_progress (book_id);

CREATE TABLE saved_links (
    id         UUID          PRIMARY KEY,
    owner_id   UUID          NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    url        VARCHAR(2048) NOT NULL,
    title      VARCHAR(200)  NOT NULL,
    note       VARCHAR(1000),
    is_read    BOOLEAN       NOT NULL DEFAULT FALSE,
    read_at    TIMESTAMPTZ,
    created_at TIMESTAMPTZ   NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ   NOT NULL DEFAULT now(),
    CONSTRAINT ck_saved_links_url CHECK (url ~* '^https?://[^[:space:]]+$'),
    CONSTRAINT ck_saved_links_title CHECK (length(btrim(title)) > 0),
    CONSTRAINT uq_saved_links_owner_url UNIQUE (owner_id, url)
);
CREATE INDEX idx_saved_links_owner_created ON saved_links (owner_id, created_at DESC);
CREATE TRIGGER trg_saved_links_updated_at BEFORE UPDATE ON saved_links
    FOR EACH ROW EXECUTE FUNCTION set_updated_at();

CREATE TABLE reading_lists (
    id          UUID         PRIMARY KEY,
    owner_id    UUID         NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    name        VARCHAR(100) NOT NULL,
    description VARCHAR(500),
    created_at  TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at  TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT ck_reading_lists_name CHECK (length(btrim(name)) > 0)
);
CREATE UNIQUE INDEX uq_reading_lists_owner_name ON reading_lists (owner_id, lower(name));
CREATE TRIGGER trg_reading_lists_updated_at BEFORE UPDATE ON reading_lists
    FOR EACH ROW EXECUTE FUNCTION set_updated_at();

CREATE TABLE reading_list_books (
    list_id  UUID        NOT NULL REFERENCES reading_lists (id) ON DELETE CASCADE,
    book_id  UUID        NOT NULL REFERENCES books (id) ON DELETE CASCADE,
    position INTEGER     NOT NULL,
    added_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    PRIMARY KEY (list_id, book_id)
);
CREATE INDEX idx_reading_list_books_book ON reading_list_books (book_id);
