-- V6: the CREATE module: creative projects with steps, materials and tools, and a photo gallery.

ALTER TABLE stored_files DROP CONSTRAINT ck_stored_files_purpose;
ALTER TABLE stored_files ADD CONSTRAINT ck_stored_files_purpose CHECK (
    purpose IN ('AVATAR', 'POST_COVER', 'BOOK_COVER', 'PROJECT_COVER', 'PROJECT_IMAGE', 'EXPERIENCE_IMAGE', 'ATTACHMENT'));

CREATE TABLE projects (
    id               UUID          PRIMARY KEY,
    owner_id         UUID          NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    title            VARCHAR(200)  NOT NULL,
    description      TEXT,
    category         VARCHAR(60),
    status           VARCHAR(11)   NOT NULL DEFAULT 'PLANNED',
    difficulty       VARCHAR(12),
    progress_percent SMALLINT      NOT NULL DEFAULT 0,
    start_date       DATE,
    target_date      DATE,
    completed_on     DATE,
    estimated_budget NUMERIC(10, 2),
    budget_currency  VARCHAR(3)    NOT NULL DEFAULT 'EUR',
    notes            TEXT,
    final_result     TEXT,
    cover_file_id    UUID          REFERENCES stored_files (id) ON DELETE SET NULL,
    version          BIGINT        NOT NULL DEFAULT 0,
    created_at       TIMESTAMPTZ   NOT NULL DEFAULT now(),
    updated_at       TIMESTAMPTZ   NOT NULL DEFAULT now(),
    CONSTRAINT ck_projects_title_not_blank CHECK (length(btrim(title)) > 0),
    CONSTRAINT ck_projects_status CHECK (status IN ('PLANNED', 'IN_PROGRESS', 'PAUSED', 'COMPLETED')),
    CONSTRAINT ck_projects_difficulty CHECK (difficulty IS NULL OR difficulty IN ('BEGINNER', 'INTERMEDIATE', 'ADVANCED')),
    CONSTRAINT ck_projects_progress CHECK (progress_percent BETWEEN 0 AND 100),
    CONSTRAINT ck_projects_planned_is_unstarted CHECK (status <> 'PLANNED' OR progress_percent = 0),
    CONSTRAINT ck_projects_completed_is_done CHECK (status <> 'COMPLETED' OR (progress_percent = 100 AND completed_on IS NOT NULL)),
    CONSTRAINT ck_projects_completed_on_only_when_completed CHECK (status = 'COMPLETED' OR completed_on IS NULL),
    CONSTRAINT ck_projects_budget CHECK (estimated_budget IS NULL OR estimated_budget >= 0),
    CONSTRAINT ck_projects_currency CHECK (budget_currency ~ '^[A-Z]{3}$'),
    CONSTRAINT ck_projects_dates_ordered CHECK (start_date IS NULL OR target_date IS NULL OR target_date >= start_date),
    CONSTRAINT ck_projects_completion_after_start CHECK (start_date IS NULL OR completed_on IS NULL OR completed_on >= start_date),
    CONSTRAINT uq_projects_cover UNIQUE (cover_file_id)
);
CREATE INDEX idx_projects_owner_updated ON projects (owner_id, updated_at DESC);
CREATE INDEX idx_projects_owner_status ON projects (owner_id, status);
CREATE TRIGGER trg_projects_updated_at BEFORE UPDATE ON projects
    FOR EACH ROW EXECUTE FUNCTION set_updated_at();

-- A stage of the project, in the order they are meant to be done. Gaps in position are fine: only the order matters.
CREATE TABLE project_steps (
    id          UUID         PRIMARY KEY,
    project_id  UUID         NOT NULL REFERENCES projects (id) ON DELETE CASCADE,
    owner_id    UUID         NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    position    INTEGER      NOT NULL,
    title       VARCHAR(200) NOT NULL,
    description TEXT,
    done        BOOLEAN      NOT NULL DEFAULT FALSE,
    done_at     TIMESTAMPTZ,
    created_at  TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at  TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT ck_project_steps_title CHECK (length(btrim(title)) > 0),
    CONSTRAINT ck_project_steps_done_at CHECK (done = (done_at IS NOT NULL)),
    CONSTRAINT uq_project_steps_project_id UNIQUE (project_id, id)
);
CREATE INDEX idx_project_steps_project ON project_steps (project_id, position);
CREATE INDEX idx_project_steps_owner ON project_steps (owner_id);
CREATE TRIGGER trg_project_steps_updated_at BEFORE UPDATE ON project_steps
    FOR EACH ROW EXECUTE FUNCTION set_updated_at();

-- Materials to buy or use and tools to have at hand. Cost is optional and in the project's currency.
CREATE TABLE project_materials (
    id         UUID           PRIMARY KEY,
    project_id UUID           NOT NULL REFERENCES projects (id) ON DELETE CASCADE,
    owner_id   UUID           NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    kind       VARCHAR(8)     NOT NULL,
    name       VARCHAR(120)   NOT NULL,
    quantity   VARCHAR(60),
    cost       NUMERIC(10, 2),
    acquired   BOOLEAN        NOT NULL DEFAULT FALSE,
    created_at TIMESTAMPTZ    NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ    NOT NULL DEFAULT now(),
    CONSTRAINT ck_project_materials_kind CHECK (kind IN ('MATERIAL', 'TOOL')),
    CONSTRAINT ck_project_materials_name CHECK (length(btrim(name)) > 0),
    CONSTRAINT ck_project_materials_cost CHECK (cost IS NULL OR cost >= 0)
);
CREATE INDEX idx_project_materials_project ON project_materials (project_id, created_at);
CREATE INDEX idx_project_materials_owner ON project_materials (owner_id);
CREATE TRIGGER trg_project_materials_updated_at BEFORE UPDATE ON project_materials
    FOR EACH ROW EXECUTE FUNCTION set_updated_at();

-- A photo in the project's gallery, optionally tied to a step. is_final marks the photos of the finished piece.
CREATE TABLE project_images (
    id         UUID         PRIMARY KEY,
    project_id UUID         NOT NULL REFERENCES projects (id) ON DELETE CASCADE,
    owner_id   UUID         NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    file_id    UUID         NOT NULL REFERENCES stored_files (id) ON DELETE CASCADE,
    step_id    UUID,
    caption    VARCHAR(200),
    is_final   BOOLEAN      NOT NULL DEFAULT FALSE,
    created_at TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT uq_project_images_file UNIQUE (file_id),
    -- A photo can only be tied to a step of its own project; deleting the step keeps the photo (step_id only is cleared).
    CONSTRAINT fk_project_images_step FOREIGN KEY (project_id, step_id)
        REFERENCES project_steps (project_id, id) ON DELETE SET NULL (step_id)
);
CREATE INDEX idx_project_images_project ON project_images (project_id, created_at);
CREATE INDEX idx_project_images_owner_created ON project_images (owner_id, created_at DESC);
CREATE INDEX idx_project_images_step ON project_images (step_id);
CREATE TRIGGER trg_project_images_updated_at BEFORE UPDATE ON project_images
    FOR EACH ROW EXECUTE FUNCTION set_updated_at();
