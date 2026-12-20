-- V4: the WRITE module. Articles (can be published) and private journal entries.
-- Content is Markdown stored as plain text; it is rendered without raw HTML on the client, so the
-- database never holds markup that could run in a reader's browser.

CREATE TABLE post_categories (
    id         SMALLINT    PRIMARY KEY,
    slug       VARCHAR(40) NOT NULL UNIQUE,
    name       VARCHAR(60) NOT NULL,
    sort_order SMALLINT    NOT NULL
);

INSERT INTO post_categories (id, slug, name, sort_order) VALUES
    (1, 'technology',          'Technology',                   1),
    (2, 'fintech',             'Fintech',                      2),
    (3, 'lifestyle',           'Lifestyle',                    3),
    (4, 'personal-development','Personal development',        4),
    (5, 'travel',              'Travel',                       5),
    (6, 'mental-health',       'Mental health & well-being',   6),
    (7, 'creativity',          'Creativity',                   7),
    (8, 'books-literature',    'Books & literature',           8);

-- Tags are shared by name (lower-case) so public discovery can use them later; listing is always
-- scoped to the caller's own posts, so one user's private tags are never visible to another.
CREATE TABLE tags (
    id         UUID        PRIMARY KEY,
    name       VARCHAR(30) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uq_tags_name UNIQUE (name),
    CONSTRAINT ck_tags_lowercase CHECK (name = lower(name))
);

CREATE TABLE posts (
    id            UUID         PRIMARY KEY,
    author_id     UUID         NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    kind          VARCHAR(10)  NOT NULL,
    status        VARCHAR(10)  NOT NULL DEFAULT 'DRAFT',
    title         VARCHAR(200) NOT NULL DEFAULT '',
    subtitle      VARCHAR(300),
    content       TEXT         NOT NULL DEFAULT '',
    excerpt       VARCHAR(300) NOT NULL DEFAULT '',
    word_count    INTEGER      NOT NULL DEFAULT 0 CHECK (word_count >= 0),
    category_id   SMALLINT     REFERENCES post_categories (id),
    cover_file_id UUID         REFERENCES stored_files (id) ON DELETE SET NULL,
    published_at  TIMESTAMPTZ,
    version       BIGINT       NOT NULL DEFAULT 0,
    created_at    TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at    TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT ck_posts_kind   CHECK (kind IN ('ARTICLE', 'JOURNAL')),
    CONSTRAINT ck_posts_status CHECK (status IN ('DRAFT', 'PRIVATE', 'PUBLISHED')),
    -- a private journal entry can never become public, whatever the application does
    CONSTRAINT ck_posts_journal_never_public CHECK (kind = 'ARTICLE' OR status <> 'PUBLISHED'),
    CONSTRAINT ck_posts_published_has_date CHECK (status <> 'PUBLISHED' OR published_at IS NOT NULL),
    -- a cover belongs to at most one post, so deleting that post can safely delete its file
    CONSTRAINT uq_posts_cover UNIQUE (cover_file_id)
);
CREATE INDEX idx_posts_author_updated ON posts (author_id, updated_at DESC);
CREATE INDEX idx_posts_published ON posts (published_at DESC) WHERE status = 'PUBLISHED';

CREATE TABLE post_tags (
    post_id UUID NOT NULL REFERENCES posts (id) ON DELETE CASCADE,
    tag_id  UUID NOT NULL REFERENCES tags (id) ON DELETE CASCADE,
    PRIMARY KEY (post_id, tag_id)
);
CREATE INDEX idx_post_tags_tag ON post_tags (tag_id);

CREATE TRIGGER trg_posts_updated_at BEFORE UPDATE ON posts
    FOR EACH ROW EXECUTE FUNCTION set_updated_at();
