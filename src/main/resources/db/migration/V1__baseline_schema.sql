-- SkillMapr baseline schema (replaces Hibernate ddl-auto).
-- Account model: a company is a tenant only; every person logs in with an individual users row.

CREATE TABLE companies (
    id              BIGSERIAL PRIMARY KEY,
    name            VARCHAR(100)  NOT NULL,
    email           VARCHAR(255)  NOT NULL,
    phone           VARCHAR(50),
    address         VARCHAR(500),
    website         VARCHAR(255),
    description     VARCHAR(1000),
    logo            VARCHAR(500),
    contact_person  VARCHAR(255),
    status          VARCHAR(20)   NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'INACTIVE')),
    created_at      TIMESTAMP(6)  NOT NULL DEFAULT now(),
    updated_at      TIMESTAMP(6)  NOT NULL DEFAULT now()
);

CREATE TABLE users (
    id          BIGSERIAL PRIMARY KEY,
    full_name   VARCHAR(255) NOT NULL,
    email       VARCHAR(255) NOT NULL,
    password    VARCHAR(255),
    role        VARCHAR(20)  NOT NULL CHECK (role IN ('SUPER_ADMIN', 'COMPANY_ADMIN', 'USER')),
    provider    VARCHAR(50),
    is_active   BOOLEAN      NOT NULL DEFAULT TRUE,
    company_id  BIGINT       REFERENCES companies (id),
    created_at  TIMESTAMP(6) NOT NULL DEFAULT now(),
    CONSTRAINT uk_users_email UNIQUE (email),
    -- Platform admins have no tenant; every other account belongs to exactly one tenant.
    CONSTRAINT ck_users_role_tenant CHECK (
        (role = 'SUPER_ADMIN' AND company_id IS NULL) OR
        (role <> 'SUPER_ADMIN' AND company_id IS NOT NULL))
);
CREATE INDEX idx_users_company ON users (company_id);

CREATE TABLE skills (
    id          BIGSERIAL PRIMARY KEY,
    name        VARCHAR(100) NOT NULL,
    description TEXT,
    category    VARCHAR(100),
    CONSTRAINT uk_skills_name UNIQUE (name)
);

CREATE TABLE user_skills (
    id        BIGSERIAL PRIMARY KEY,
    user_id   BIGINT  NOT NULL REFERENCES users (id),
    skill_id  BIGINT  NOT NULL REFERENCES skills (id),
    certified BOOLEAN NOT NULL DEFAULT FALSE,
    CONSTRAINT uk_user_skills_user_skill UNIQUE (user_id, skill_id)
);

CREATE TABLE experiences (
    id                  BIGSERIAL PRIMARY KEY,
    description         TEXT,
    years_of_experience INTEGER     NOT NULL CHECK (years_of_experience >= 0),
    level               VARCHAR(20) NOT NULL CHECK (level IN ('BEGINNER', 'INTERMEDIATE', 'ADVANCED', 'EXPERT')),
    user_id             BIGINT      NOT NULL REFERENCES users (id),
    skill_id            BIGINT      NOT NULL REFERENCES skills (id)
);
CREATE INDEX idx_experiences_user ON experiences (user_id);
CREATE INDEX idx_experiences_skill ON experiences (skill_id);

CREATE TABLE projects (
    id          BIGSERIAL PRIMARY KEY,
    name        VARCHAR(100) NOT NULL,
    description TEXT,
    company_id  BIGINT       NOT NULL REFERENCES companies (id)
);
CREATE INDEX idx_projects_company ON projects (company_id);

CREATE TABLE project_required_skills (
    project_id BIGINT NOT NULL REFERENCES projects (id),
    skill_id   BIGINT NOT NULL REFERENCES skills (id),
    PRIMARY KEY (project_id, skill_id)
);

-- Existing entity kept unchanged pending product decision (AUDIT_REPORT.md Q9); no API uses it.
CREATE TABLE cr_profiles (
    id          BIGSERIAL PRIMARY KEY,
    user_id     BIGINT NOT NULL REFERENCES users (id),
    project_id  BIGINT NOT NULL REFERENCES projects (id),
    content     TEXT,
    created_at  TIMESTAMP(6),
    updated_at  TIMESTAMP(6)
);
CREATE INDEX idx_cr_profiles_user_project ON cr_profiles (user_id, project_id);
CREATE INDEX idx_cr_profiles_project ON cr_profiles (project_id);
