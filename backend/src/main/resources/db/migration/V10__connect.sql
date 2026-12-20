-- V10: CONNECT. Public profiles (opt-in), follows, likes, comments, bookmarks, in-app notifications and reports.
-- Nothing here makes content public: only what its own module already published (an article, a PUBLIC experience)
-- can be liked, commented, bookmarked or reported. target_id has no foreign key because the target lives in another
-- module's table; reads always resolve it through that module, so a target that is no longer public simply disappears.

-- A profile is private until its owner says otherwise.
ALTER TABLE user_profiles ADD COLUMN public_profile BOOLEAN NOT NULL DEFAULT FALSE;
CREATE INDEX idx_user_profiles_public ON user_profiles (lower(display_name)) WHERE public_profile;

CREATE TABLE follows (
    id          UUID        PRIMARY KEY,
    follower_id UUID        NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    followee_id UUID        NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    created_at  TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at  TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uq_follows UNIQUE (follower_id, followee_id),
    CONSTRAINT ck_follows_not_self CHECK (follower_id <> followee_id)
);
CREATE INDEX idx_follows_followee ON follows (followee_id, created_at DESC);
CREATE INDEX idx_follows_follower ON follows (follower_id, created_at DESC);
CREATE TRIGGER trg_follows_updated_at BEFORE UPDATE ON follows FOR EACH ROW EXECUTE FUNCTION set_updated_at();

CREATE TABLE content_likes (
    id          UUID        PRIMARY KEY,
    user_id     UUID        NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    target_type VARCHAR(10) NOT NULL,
    target_id   UUID        NOT NULL,
    created_at  TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at  TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uq_content_likes UNIQUE (user_id, target_type, target_id),
    CONSTRAINT ck_content_likes_type CHECK (target_type IN ('ARTICLE', 'EXPERIENCE'))
);
CREATE INDEX idx_content_likes_target ON content_likes (target_type, target_id);
CREATE TRIGGER trg_content_likes_updated_at BEFORE UPDATE ON content_likes FOR EACH ROW EXECUTE FUNCTION set_updated_at();

CREATE TABLE bookmarks (
    id          UUID        PRIMARY KEY,
    user_id     UUID        NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    target_type VARCHAR(10) NOT NULL,
    target_id   UUID        NOT NULL,
    created_at  TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at  TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uq_bookmarks UNIQUE (user_id, target_type, target_id),
    CONSTRAINT ck_bookmarks_type CHECK (target_type IN ('ARTICLE', 'EXPERIENCE'))
);
CREATE INDEX idx_bookmarks_user ON bookmarks (user_id, created_at DESC);
CREATE INDEX idx_bookmarks_target ON bookmarks (target_type, target_id);
CREATE TRIGGER trg_bookmarks_updated_at BEFORE UPDATE ON bookmarks FOR EACH ROW EXECUTE FUNCTION set_updated_at();

CREATE TABLE comments (
    id          UUID          PRIMARY KEY,
    author_id   UUID          NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    target_type VARCHAR(10)   NOT NULL,
    target_id   UUID          NOT NULL,
    body        VARCHAR(1000) NOT NULL,
    created_at  TIMESTAMPTZ   NOT NULL DEFAULT now(),
    updated_at  TIMESTAMPTZ   NOT NULL DEFAULT now(),
    CONSTRAINT ck_comments_type CHECK (target_type IN ('ARTICLE', 'EXPERIENCE')),
    CONSTRAINT ck_comments_body_not_blank CHECK (length(btrim(body)) > 0)
);
CREATE INDEX idx_comments_target ON comments (target_type, target_id, created_at, id);
CREATE INDEX idx_comments_author ON comments (author_id);
CREATE TRIGGER trg_comments_updated_at BEFORE UPDATE ON comments FOR EACH ROW EXECUTE FUNCTION set_updated_at();

-- What happened to a person, told to them in the app. A like or a follow is only ever announced once per person and
-- target, so liking and unliking cannot be used to pester someone.
CREATE TABLE notifications (
    id           UUID         PRIMARY KEY,
    recipient_id UUID         NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    type         VARCHAR(10)  NOT NULL,
    actor_id     UUID         NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    target_type  VARCHAR(10),
    target_id    UUID,
    title        VARCHAR(200),
    excerpt      VARCHAR(200),
    read_at      TIMESTAMPTZ,
    created_at   TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at   TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT ck_notifications_type CHECK (type IN ('FOLLOWED', 'LIKED', 'COMMENTED')),
    CONSTRAINT ck_notifications_not_self CHECK (recipient_id <> actor_id)
);
CREATE INDEX idx_notifications_recipient ON notifications (recipient_id, created_at DESC);
CREATE INDEX idx_notifications_unread ON notifications (recipient_id) WHERE read_at IS NULL;
CREATE UNIQUE INDEX uq_notifications_once ON notifications
    (recipient_id, type, actor_id, coalesce(target_id, '00000000-0000-0000-0000-000000000000'::uuid))
    WHERE type IN ('FOLLOWED', 'LIKED');
CREATE TRIGGER trg_notifications_updated_at BEFORE UPDATE ON notifications FOR EACH ROW EXECUTE FUNCTION set_updated_at();

CREATE TABLE reports (
    id          UUID         PRIMARY KEY,
    reporter_id UUID         NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    target_type VARCHAR(10)  NOT NULL,
    target_id   UUID         NOT NULL,
    reason      VARCHAR(13)  NOT NULL,
    details     VARCHAR(500),
    status      VARCHAR(9)   NOT NULL DEFAULT 'OPEN',
    resolved_by UUID         REFERENCES users (id) ON DELETE SET NULL,
    resolved_at TIMESTAMPTZ,
    note        VARCHAR(500),
    created_at  TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at  TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT ck_reports_type CHECK (target_type IN ('ARTICLE', 'EXPERIENCE', 'COMMENT', 'PROFILE')),
    CONSTRAINT ck_reports_reason CHECK (reason IN ('SPAM', 'HARASSMENT', 'INAPPROPRIATE', 'OTHER')),
    CONSTRAINT ck_reports_status CHECK (status IN ('OPEN', 'RESOLVED', 'DISMISSED')),
    CONSTRAINT ck_reports_resolved CHECK ((status = 'OPEN') = (resolved_at IS NULL))
);
-- A person can have one open report per target; once it is handled they may report again.
CREATE UNIQUE INDEX uq_reports_open ON reports (reporter_id, target_type, target_id) WHERE status = 'OPEN';
CREATE INDEX idx_reports_status ON reports (status, created_at);
CREATE TRIGGER trg_reports_updated_at BEFORE UPDATE ON reports FOR EACH ROW EXECUTE FUNCTION set_updated_at();
