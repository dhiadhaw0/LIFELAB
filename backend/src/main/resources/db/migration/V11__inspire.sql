-- V11: Inspire. The Idea Box (things a person wants to remember to try, write or make) and creative challenges (a few
-- days of doing something small, one day at a time). Both are private to their owner.

CREATE TABLE ideas (
    id         UUID          PRIMARY KEY,
    owner_id   UUID          NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    title      VARCHAR(200)  NOT NULL,
    note       TEXT,
    area       VARCHAR(10),
    status     VARCHAR(10)   NOT NULL DEFAULT 'NEW',
    pinned     BOOLEAN       NOT NULL DEFAULT FALSE,
    version    BIGINT        NOT NULL DEFAULT 0,
    created_at TIMESTAMPTZ   NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ   NOT NULL DEFAULT now(),
    CONSTRAINT ck_ideas_title_not_blank CHECK (length(btrim(title)) > 0),
    CONSTRAINT ck_ideas_note_length CHECK (note IS NULL OR length(note) <= 5000),
    CONSTRAINT ck_ideas_area CHECK (area IS NULL OR area IN ('WRITE', 'READ', 'CREATE', 'EXPLORE', 'GROW')),
    CONSTRAINT ck_ideas_status CHECK (status IN ('NEW', 'EXPLORING', 'DONE', 'SHELVED'))
);
CREATE INDEX idx_ideas_owner ON ideas (owner_id, pinned DESC, updated_at DESC);
CREATE TRIGGER trg_ideas_updated_at BEFORE UPDATE ON ideas
    FOR EACH ROW EXECUTE FUNCTION set_updated_at();

CREATE TABLE challenges (
    id           UUID          PRIMARY KEY,
    owner_id     UUID          NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    title        VARCHAR(200)  NOT NULL,
    description  TEXT,
    area         VARCHAR(10),
    catalog_key  VARCHAR(40),
    total_days   SMALLINT      NOT NULL,
    start_date   DATE          NOT NULL,
    status       VARCHAR(10)   NOT NULL DEFAULT 'ACTIVE',
    completed_on DATE,
    version      BIGINT        NOT NULL DEFAULT 0,
    created_at   TIMESTAMPTZ   NOT NULL DEFAULT now(),
    updated_at   TIMESTAMPTZ   NOT NULL DEFAULT now(),
    CONSTRAINT ck_challenges_title_not_blank CHECK (length(btrim(title)) > 0),
    CONSTRAINT ck_challenges_area CHECK (area IS NULL OR area IN ('WRITE', 'READ', 'CREATE', 'EXPLORE', 'GROW')),
    CONSTRAINT ck_challenges_days CHECK (total_days BETWEEN 3 AND 60),
    CONSTRAINT ck_challenges_status CHECK (status IN ('ACTIVE', 'COMPLETED', 'LET_GO')),
    CONSTRAINT ck_challenges_completed CHECK ((status = 'COMPLETED') = (completed_on IS NOT NULL))
);
CREATE INDEX idx_challenges_owner ON challenges (owner_id, status, updated_at DESC);
CREATE TRIGGER trg_challenges_updated_at BEFORE UPDATE ON challenges
    FOR EACH ROW EXECUTE FUNCTION set_updated_at();

CREATE TABLE challenge_days (
    id           UUID          PRIMARY KEY,
    challenge_id UUID          NOT NULL REFERENCES challenges (id) ON DELETE CASCADE,
    owner_id     UUID          NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    day_number   SMALLINT      NOT NULL,
    done_on      DATE          NOT NULL,
    note         VARCHAR(500),
    created_at   TIMESTAMPTZ   NOT NULL DEFAULT now(),
    updated_at   TIMESTAMPTZ   NOT NULL DEFAULT now(),
    CONSTRAINT uq_challenge_days UNIQUE (challenge_id, day_number),
    CONSTRAINT ck_challenge_days_number CHECK (day_number BETWEEN 1 AND 60)
);
CREATE INDEX idx_challenge_days_owner ON challenge_days (owner_id);
CREATE TRIGGER trg_challenge_days_updated_at BEFORE UPDATE ON challenge_days
    FOR EACH ROW EXECUTE FUNCTION set_updated_at();
