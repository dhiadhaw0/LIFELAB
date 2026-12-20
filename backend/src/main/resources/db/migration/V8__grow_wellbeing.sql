-- V8: the GROW module: goals and milestones, weekly objectives, habits and their logs, the personal journal
-- (reflections, gratitude, daily achievements, self-development activities) and the mood journal.
-- Everything here is private to its owner: there is deliberately no visibility column.

CREATE TABLE goals (
    id               UUID          PRIMARY KEY,
    owner_id         UUID          NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    title            VARCHAR(200)  NOT NULL,
    description      TEXT,
    category         VARCHAR(60),
    status           VARCHAR(8)    NOT NULL DEFAULT 'ACTIVE',
    target_date      DATE,
    progress_percent SMALLINT      NOT NULL DEFAULT 0,
    achieved_on      DATE,
    version          BIGINT        NOT NULL DEFAULT 0,
    created_at       TIMESTAMPTZ   NOT NULL DEFAULT now(),
    updated_at       TIMESTAMPTZ   NOT NULL DEFAULT now(),
    CONSTRAINT ck_goals_title_not_blank CHECK (length(btrim(title)) > 0),
    CONSTRAINT ck_goals_status CHECK (status IN ('ACTIVE', 'ACHIEVED', 'PAUSED', 'LET_GO')),
    CONSTRAINT ck_goals_progress CHECK (progress_percent BETWEEN 0 AND 100),
    CONSTRAINT ck_goals_achieved_on CHECK ((status = 'ACHIEVED') = (achieved_on IS NOT NULL))
);
CREATE INDEX idx_goals_owner_updated ON goals (owner_id, updated_at DESC);
CREATE INDEX idx_goals_owner_status ON goals (owner_id, status);
CREATE TRIGGER trg_goals_updated_at BEFORE UPDATE ON goals
    FOR EACH ROW EXECUTE FUNCTION set_updated_at();

-- Small steps towards a goal. When a goal has any, its progress is the share that is done.
CREATE TABLE goal_milestones (
    id         UUID         PRIMARY KEY,
    goal_id    UUID         NOT NULL REFERENCES goals (id) ON DELETE CASCADE,
    owner_id   UUID         NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    position   INTEGER      NOT NULL,
    title      VARCHAR(200) NOT NULL,
    done       BOOLEAN      NOT NULL DEFAULT FALSE,
    done_at    TIMESTAMPTZ,
    created_at TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT ck_goal_milestones_title_not_blank CHECK (length(btrim(title)) > 0),
    CONSTRAINT ck_goal_milestones_done CHECK (done = (done_at IS NOT NULL)),
    CONSTRAINT uq_goal_milestones_position UNIQUE (goal_id, position)
);
CREATE INDEX idx_goal_milestones_owner ON goal_milestones (owner_id);
CREATE TRIGGER trg_goal_milestones_updated_at BEFORE UPDATE ON goal_milestones
    FOR EACH ROW EXECUTE FUNCTION set_updated_at();

-- What the week is for. week_start is the Monday of the (ISO) week.
CREATE TABLE weekly_objectives (
    id         UUID         PRIMARY KEY,
    owner_id   UUID         NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    week_start DATE         NOT NULL,
    title      VARCHAR(200) NOT NULL,
    done       BOOLEAN      NOT NULL DEFAULT FALSE,
    goal_id    UUID         REFERENCES goals (id) ON DELETE SET NULL,
    created_at TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT ck_weekly_objectives_title_not_blank CHECK (length(btrim(title)) > 0),
    CONSTRAINT ck_weekly_objectives_monday CHECK (extract(isodow FROM week_start) = 1)
);
CREATE INDEX idx_weekly_objectives_owner_week ON weekly_objectives (owner_id, week_start);
CREATE TRIGGER trg_weekly_objectives_updated_at BEFORE UPDATE ON weekly_objectives
    FOR EACH ROW EXECUTE FUNCTION set_updated_at();

CREATE TABLE habits (
    id              UUID         PRIMARY KEY,
    owner_id        UUID         NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    name            VARCHAR(120) NOT NULL,
    description     VARCHAR(500),
    target_per_week SMALLINT     NOT NULL DEFAULT 7,
    archived        BOOLEAN      NOT NULL DEFAULT FALSE,
    version         BIGINT       NOT NULL DEFAULT 0,
    created_at      TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at      TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT ck_habits_name_not_blank CHECK (length(btrim(name)) > 0),
    CONSTRAINT ck_habits_target CHECK (target_per_week BETWEEN 1 AND 7)
);
CREATE INDEX idx_habits_owner ON habits (owner_id, archived);
CREATE TRIGGER trg_habits_updated_at BEFORE UPDATE ON habits
    FOR EACH ROW EXECUTE FUNCTION set_updated_at();

-- A day on which a habit was done. A day without a row is simply a day without a mark: nothing is recorded as "missed".
CREATE TABLE habit_logs (
    id         UUID        PRIMARY KEY,
    habit_id   UUID        NOT NULL REFERENCES habits (id) ON DELETE CASCADE,
    owner_id   UUID        NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    log_date   DATE        NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uq_habit_logs_day UNIQUE (habit_id, log_date)
);
CREATE INDEX idx_habit_logs_owner_date ON habit_logs (owner_id, log_date DESC);
CREATE TRIGGER trg_habit_logs_updated_at BEFORE UPDATE ON habit_logs
    FOR EACH ROW EXECUTE FUNCTION set_updated_at();

CREATE TABLE journal_entries (
    id         UUID         PRIMARY KEY,
    owner_id   UUID         NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    kind       VARCHAR(11)  NOT NULL,
    title      VARCHAR(200),
    content    TEXT         NOT NULL,
    entry_date DATE         NOT NULL,
    minutes    SMALLINT,
    version    BIGINT       NOT NULL DEFAULT 0,
    created_at TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT ck_journal_entries_kind CHECK (kind IN ('REFLECTION', 'GRATITUDE', 'ACHIEVEMENT', 'ACTIVITY')),
    CONSTRAINT ck_journal_entries_content_not_blank CHECK (length(btrim(content)) > 0),
    CONSTRAINT ck_journal_entries_minutes CHECK (minutes IS NULL OR (kind = 'ACTIVITY' AND minutes BETWEEN 1 AND 1440))
);
CREATE INDEX idx_journal_entries_owner_date ON journal_entries (owner_id, entry_date DESC, created_at DESC);
CREATE INDEX idx_journal_entries_owner_kind ON journal_entries (owner_id, kind);
CREATE TRIGGER trg_journal_entries_updated_at BEFORE UPDATE ON journal_entries
    FOR EACH ROW EXECUTE FUNCTION set_updated_at();

-- One check-in per day. Mood and energy are self-reported on a 1 to 5 scale, for personal reflection only.
CREATE TABLE mood_entries (
    id         UUID          PRIMARY KEY,
    owner_id   UUID          NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    entry_date DATE          NOT NULL,
    mood       SMALLINT      NOT NULL,
    energy     SMALLINT,
    note       VARCHAR(2000),
    created_at TIMESTAMPTZ   NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ   NOT NULL DEFAULT now(),
    CONSTRAINT ck_mood_entries_mood CHECK (mood BETWEEN 1 AND 5),
    CONSTRAINT ck_mood_entries_energy CHECK (energy IS NULL OR energy BETWEEN 1 AND 5),
    CONSTRAINT uq_mood_entries_day UNIQUE (owner_id, entry_date)
);
CREATE TRIGGER trg_mood_entries_updated_at BEFORE UPDATE ON mood_entries
    FOR EACH ROW EXECUTE FUNCTION set_updated_at();
