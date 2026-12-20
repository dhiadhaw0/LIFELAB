-- V9: My Life Journey. The timeline itself is computed from the other modules' own data (see MomentSource), so the only
-- thing stored here is what a person writes on it by hand: their own life moments. Private to their owner.

CREATE TABLE life_moments (
    id          UUID          PRIMARY KEY,
    owner_id    UUID          NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    title       VARCHAR(200)  NOT NULL,
    note        VARCHAR(2000),
    moment_date DATE          NOT NULL,
    version     BIGINT        NOT NULL DEFAULT 0,
    created_at  TIMESTAMPTZ   NOT NULL DEFAULT now(),
    updated_at  TIMESTAMPTZ   NOT NULL DEFAULT now(),
    CONSTRAINT ck_life_moments_title_not_blank CHECK (length(btrim(title)) > 0)
);
CREATE INDEX idx_life_moments_owner_date ON life_moments (owner_id, moment_date DESC);
CREATE TRIGGER trg_life_moments_updated_at BEFORE UPDATE ON life_moments
    FOR EACH ROW EXECUTE FUNCTION set_updated_at();
