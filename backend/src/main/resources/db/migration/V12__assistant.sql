-- V12: Assistant. Only a per-person, per-day counter that enforces the daily limit. What a person asks and what the
-- assistant answers is never stored.

CREATE TABLE assistant_usage (
    user_id UUID    NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    day     DATE    NOT NULL,
    uses    INTEGER NOT NULL DEFAULT 0,
    PRIMARY KEY (user_id, day),
    CONSTRAINT ck_assistant_usage_uses CHECK (uses >= 0)
);
