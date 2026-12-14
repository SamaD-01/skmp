-- Phase 2-6 domain (approved product decisions, see checklist.md execution log 2026-12-14):
--  * companies are archived, never hard-deleted;
--  * a collaborator's skill declaration (experiences) is PENDING until a company admin approves/rejects it;
--  * projects have a lifecycle, join requests and assignments;
--  * learning paths are ordered steps assigned to collaborators.

-- ---------------------------------------------------------------- companies: archive
ALTER TABLE companies DROP CONSTRAINT IF EXISTS companies_status_check;
ALTER TABLE companies ADD CONSTRAINT ck_companies_status CHECK (status IN ('ACTIVE', 'INACTIVE', 'ARCHIVED'));
ALTER TABLE companies ADD COLUMN archived_at TIMESTAMP(6);

-- ---------------------------------------------------------------- skills: declaration + validation
-- user_skills (boolean "certified", never exposed by the API) is replaced by the status workflow below.
DROP TABLE user_skills;

ALTER TABLE experiences
    ADD COLUMN status           VARCHAR(20)  NOT NULL DEFAULT 'PENDING',
    ADD COLUMN rejection_reason VARCHAR(500),
    ADD COLUMN reviewed_by      BIGINT REFERENCES users (id) ON DELETE SET NULL,
    ADD COLUMN reviewed_at      TIMESTAMP(6),
    ADD COLUMN created_at       TIMESTAMP(6) NOT NULL DEFAULT now(),
    ADD COLUMN updated_at       TIMESTAMP(6) NOT NULL DEFAULT now(),
    ADD CONSTRAINT ck_experiences_status CHECK (status IN ('PENDING', 'APPROVED', 'REJECTED')),
    ADD CONSTRAINT uk_experiences_user_skill UNIQUE (user_id, skill_id);
ALTER TABLE experiences DROP CONSTRAINT experiences_user_id_fkey,
    ADD CONSTRAINT fk_experiences_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE;
CREATE INDEX idx_experiences_status ON experiences (status);

-- ---------------------------------------------------------------- projects: lifecycle + staffing
ALTER TABLE projects
    ADD COLUMN status     VARCHAR(20)  NOT NULL DEFAULT 'OPEN',
    ADD COLUMN start_date DATE,
    ADD COLUMN end_date   DATE,
    ADD COLUMN created_at TIMESTAMP(6) NOT NULL DEFAULT now(),
    ADD CONSTRAINT ck_projects_status CHECK (status IN ('OPEN', 'IN_PROGRESS', 'CLOSED')),
    ADD CONSTRAINT ck_projects_dates CHECK (start_date IS NULL OR end_date IS NULL OR end_date >= start_date);

CREATE TABLE project_requests (
    id          BIGSERIAL PRIMARY KEY,
    project_id  BIGINT       NOT NULL REFERENCES projects (id) ON DELETE CASCADE,
    user_id     BIGINT       NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    status      VARCHAR(20)  NOT NULL DEFAULT 'PENDING'
                CHECK (status IN ('PENDING', 'APPROVED', 'REJECTED', 'WITHDRAWN')),
    message     VARCHAR(1000),
    decision_reason VARCHAR(500),
    decided_by  BIGINT REFERENCES users (id) ON DELETE SET NULL,
    decided_at  TIMESTAMP(6),
    created_at  TIMESTAMP(6) NOT NULL DEFAULT now()
);
-- At most one PENDING request per collaborator and project.
CREATE UNIQUE INDEX uk_project_requests_one_pending ON project_requests (project_id, user_id) WHERE status = 'PENDING';
CREATE INDEX idx_project_requests_user ON project_requests (user_id);

CREATE TABLE project_assignments (
    id          BIGSERIAL PRIMARY KEY,
    project_id  BIGINT       NOT NULL REFERENCES projects (id) ON DELETE CASCADE,
    user_id     BIGINT       NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    assigned_by BIGINT REFERENCES users (id) ON DELETE SET NULL,
    assigned_at TIMESTAMP(6) NOT NULL DEFAULT now(),
    CONSTRAINT uk_project_assignments UNIQUE (project_id, user_id)
);
CREATE INDEX idx_project_assignments_user ON project_assignments (user_id);

-- ---------------------------------------------------------------- learning paths
CREATE TABLE learning_paths (
    id              BIGSERIAL PRIMARY KEY,
    company_id      BIGINT        NOT NULL REFERENCES companies (id),
    title           VARCHAR(150)  NOT NULL,
    description     VARCHAR(2000),
    target_skill_id BIGINT REFERENCES skills (id),
    created_by      BIGINT REFERENCES users (id) ON DELETE SET NULL,
    created_at      TIMESTAMP(6)  NOT NULL DEFAULT now()
);
CREATE INDEX idx_learning_paths_company ON learning_paths (company_id);

CREATE TABLE learning_steps (
    id        BIGSERIAL PRIMARY KEY,
    path_id   BIGINT       NOT NULL REFERENCES learning_paths (id) ON DELETE CASCADE,
    position  INTEGER      NOT NULL CHECK (position >= 0),
    title     VARCHAR(200) NOT NULL,
    url       VARCHAR(1000)
);
CREATE INDEX idx_learning_steps_path ON learning_steps (path_id);

CREATE TABLE learning_assignments (
    id           BIGSERIAL PRIMARY KEY,
    path_id      BIGINT       NOT NULL REFERENCES learning_paths (id) ON DELETE CASCADE,
    user_id      BIGINT       NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    due_date     DATE,
    assigned_by  BIGINT REFERENCES users (id) ON DELETE SET NULL,
    assigned_at  TIMESTAMP(6) NOT NULL DEFAULT now(),
    completed_at TIMESTAMP(6),
    CONSTRAINT uk_learning_assignments UNIQUE (path_id, user_id)
);
CREATE INDEX idx_learning_assignments_user ON learning_assignments (user_id);

CREATE TABLE learning_step_completions (
    assignment_id BIGINT       NOT NULL REFERENCES learning_assignments (id) ON DELETE CASCADE,
    step_id       BIGINT       NOT NULL REFERENCES learning_steps (id) ON DELETE CASCADE,
    completed_at  TIMESTAMP(6) NOT NULL DEFAULT now(),
    PRIMARY KEY (assignment_id, step_id)
);
