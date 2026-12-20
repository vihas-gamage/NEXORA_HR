-- NEXORA HR - Phase 1 Foundation Schema (PostgreSQL 16)
-- All timestamps stored in UTC (TIMESTAMPTZ); all money stored in integer minor units + ISO currency code.

CREATE EXTENSION IF NOT EXISTS "pgcrypto";

-- 1. Companies (Tenants)
CREATE TABLE companies (
    id              UUID PRIMARY KEY,
    code            VARCHAR(32)  NOT NULL UNIQUE,
    name            VARCHAR(160) NOT NULL,
    legal_name      VARCHAR(200) NOT NULL,
    plan_tier       VARCHAR(32)  NOT NULL DEFAULT 'ENTERPRISE',
    primary_color   VARCHAR(16)  NOT NULL DEFAULT '#5B4BFF',
    accent_color    VARCHAR(16)  NOT NULL DEFAULT '#06B6D4',
    logo_url        VARCHAR(512),
    default_locale  VARCHAR(12)  NOT NULL DEFAULT 'en',
    default_currency VARCHAR(3)  NOT NULL DEFAULT 'LKR',
    status          VARCHAR(24)  NOT NULL DEFAULT 'ACTIVE',
    created_at      TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);

-- 2. Country Entities
CREATE TABLE country_entities (
    id                  UUID PRIMARY KEY,
    company_id          UUID         NOT NULL REFERENCES companies(id) ON DELETE CASCADE,
    country_code        VARCHAR(2)   NOT NULL,
    name                VARCHAR(160) NOT NULL,
    registration_number VARCHAR(80),
    currency_code       VARCHAR(3)   NOT NULL,
    timezone            VARCHAR(64)  NOT NULL,
    default_language    VARCHAR(12)  NOT NULL DEFAULT 'en',
    working_days_json   TEXT         NOT NULL DEFAULT '["MON","TUE","WED","THU","FRI"]',
    is_active           BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at          TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at          TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_country_entity_company_code UNIQUE (company_id, country_code)
);
CREATE INDEX idx_country_entities_company ON country_entities(company_id);

-- 3. Branches
CREATE TABLE branches (
    id                UUID PRIMARY KEY,
    company_id        UUID         NOT NULL REFERENCES companies(id) ON DELETE CASCADE,
    country_entity_id UUID         NOT NULL REFERENCES country_entities(id) ON DELETE CASCADE,
    code              VARCHAR(32)  NOT NULL,
    name              VARCHAR(160) NOT NULL,
    city              VARCHAR(100) NOT NULL,
    address           VARCHAR(300),
    timezone          VARCHAR(64)  NOT NULL,
    is_headquarters   BOOLEAN      NOT NULL DEFAULT FALSE,
    is_active         BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at        TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at        TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_branch_company_code UNIQUE (company_id, code)
);
CREATE INDEX idx_branches_company ON branches(company_id);

-- 4. Departments
CREATE TABLE departments (
    id               UUID PRIMARY KEY,
    company_id       UUID         NOT NULL REFERENCES companies(id) ON DELETE CASCADE,
    branch_id        UUID         REFERENCES branches(id) ON DELETE SET NULL,
    code             VARCHAR(32)  NOT NULL,
    name             VARCHAR(160) NOT NULL,
    cost_center      VARCHAR(64),
    head_employee_id UUID,
    is_active        BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at       TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at       TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_department_company_code UNIQUE (company_id, code)
);
CREATE INDEX idx_departments_company ON departments(company_id);

-- 5. Teams
CREATE TABLE teams (
    id               UUID PRIMARY KEY,
    company_id       UUID         NOT NULL REFERENCES companies(id) ON DELETE CASCADE,
    department_id    UUID         NOT NULL REFERENCES departments(id) ON DELETE CASCADE,
    code             VARCHAR(32)  NOT NULL,
    name             VARCHAR(160) NOT NULL,
    lead_employee_id UUID,
    created_at       TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at       TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_team_company_code UNIQUE (company_id, code)
);
CREATE INDEX idx_teams_company ON teams(company_id);

-- 6. Granular Permissions (Global catalog)
CREATE TABLE permissions (
    id          UUID PRIMARY KEY,
    code        VARCHAR(96)  NOT NULL UNIQUE,
    module      VARCHAR(48)  NOT NULL,
    resource    VARCHAR(48)  NOT NULL,
    action      VARCHAR(48)  NOT NULL,
    description VARCHAR(255) NOT NULL
);

-- 7. Roles (Per-company, including seeded system roles)
CREATE TABLE roles (
    id          UUID PRIMARY KEY,
    company_id  UUID         NOT NULL REFERENCES companies(id) ON DELETE CASCADE,
    code        VARCHAR(48)  NOT NULL,
    name        VARCHAR(120) NOT NULL,
    description VARCHAR(255),
    scope_type  VARCHAR(24)  NOT NULL DEFAULT 'COMPANY',
    is_system   BOOLEAN      NOT NULL DEFAULT FALSE,
    created_at  TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at  TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_role_company_code UNIQUE (company_id, code)
);
CREATE INDEX idx_roles_company ON roles(company_id);

CREATE TABLE role_permissions (
    role_id       UUID NOT NULL REFERENCES roles(id) ON DELETE CASCADE,
    permission_id UUID NOT NULL REFERENCES permissions(id) ON DELETE CASCADE,
    PRIMARY KEY (role_id, permission_id)
);

-- 8. Employees
CREATE TABLE employees (
    id                      UUID PRIMARY KEY,
    company_id              UUID         NOT NULL REFERENCES companies(id) ON DELETE CASCADE,
    country_entity_id       UUID         NOT NULL REFERENCES country_entities(id),
    branch_id               UUID         NOT NULL REFERENCES branches(id),
    department_id           UUID         NOT NULL REFERENCES departments(id),
    team_id                 UUID         REFERENCES teams(id) ON DELETE SET NULL,
    manager_id              UUID         REFERENCES employees(id) ON DELETE SET NULL,
    employee_code           VARCHAR(32)  NOT NULL,
    first_name              VARCHAR(80)  NOT NULL,
    last_name               VARCHAR(80)  NOT NULL,
    full_name               VARCHAR(165) NOT NULL,
    work_email              VARCHAR(180) NOT NULL,
    personal_email          VARCHAR(180),
    phone                   VARCHAR(40),
    emergency_contact_name  VARCHAR(140),
    emergency_contact_phone VARCHAR(40),
    national_id_encrypted   TEXT,
    national_id_last4       VARCHAR(8),
    designation             VARCHAR(140) NOT NULL,
    employment_type         VARCHAR(24)  NOT NULL DEFAULT 'FULL_TIME',
    status                  VARCHAR(24)  NOT NULL DEFAULT 'ACTIVE',
    join_date               DATE         NOT NULL,
    probation_end_date      DATE,
    exit_date               DATE,
    base_salary_minor       BIGINT       NOT NULL DEFAULT 0,
    salary_currency         VARCHAR(3)   NOT NULL DEFAULT 'LKR',
    pay_frequency           VARCHAR(24)  NOT NULL DEFAULT 'MONTHLY',
    bank_name               VARCHAR(120),
    bank_branch             VARCHAR(120),
    bank_account_encrypted  TEXT,
    bank_account_last4      VARCHAR(8),
    avatar_url              VARCHAR(512),
    work_location_mode      VARCHAR(24)  NOT NULL DEFAULT 'ONSITE',
    skills_json             TEXT         NOT NULL DEFAULT '[]',
    qualifications_json     TEXT         NOT NULL DEFAULT '[]',
    created_at              TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at              TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_employee_company_code UNIQUE (company_id, employee_code),
    CONSTRAINT uq_employee_company_email UNIQUE (company_id, work_email)
);
CREATE INDEX idx_employees_company ON employees(company_id);
CREATE INDEX idx_employees_branch ON employees(company_id, branch_id);
CREATE INDEX idx_employees_department ON employees(company_id, department_id);
CREATE INDEX idx_employees_manager ON employees(company_id, manager_id);
CREATE INDEX idx_employees_status ON employees(company_id, status);

-- 9. Employment History & Timeline Records
CREATE TABLE employment_records (
    id             UUID PRIMARY KEY,
    company_id     UUID         NOT NULL REFERENCES companies(id) ON DELETE CASCADE,
    employee_id    UUID         NOT NULL REFERENCES employees(id) ON DELETE CASCADE,
    event_type     VARCHAR(32)  NOT NULL,
    effective_date DATE         NOT NULL,
    title          VARCHAR(180) NOT NULL,
    description    TEXT,
    previous_value VARCHAR(255),
    new_value      VARCHAR(255),
    created_by     UUID,
    created_at     TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);
CREATE INDEX idx_emp_records_employee ON employment_records(company_id, employee_id, effective_date DESC);

-- 10. Onboarding Checklist Tasks
CREATE TABLE onboarding_tasks (
    id           UUID PRIMARY KEY,
    company_id   UUID         NOT NULL REFERENCES companies(id) ON DELETE CASCADE,
    employee_id  UUID         NOT NULL REFERENCES employees(id) ON DELETE CASCADE,
    title        VARCHAR(180) NOT NULL,
    category     VARCHAR(48)  NOT NULL,
    assigned_role VARCHAR(48) NOT NULL DEFAULT 'HR_MANAGER',
    due_date     DATE,
    completed    BOOLEAN      NOT NULL DEFAULT FALSE,
    completed_at TIMESTAMPTZ,
    completed_by UUID,
    created_at   TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);
CREATE INDEX idx_onboarding_employee ON onboarding_tasks(company_id, employee_id);

-- 11. Users & Authentication
CREATE TABLE users (
    id                    UUID PRIMARY KEY,
    company_id            UUID         NOT NULL REFERENCES companies(id) ON DELETE CASCADE,
    employee_id           UUID         REFERENCES employees(id) ON DELETE SET NULL,
    email                 VARCHAR(180) NOT NULL UNIQUE,
    password_hash         VARCHAR(255) NOT NULL,
    full_name             VARCHAR(165) NOT NULL,
    preferred_locale      VARCHAR(12)  NOT NULL DEFAULT 'en',
    theme_preference      VARCHAR(16)  NOT NULL DEFAULT 'system',
    totp_enabled          BOOLEAN      NOT NULL DEFAULT FALSE,
    totp_secret_encrypted TEXT,
    failed_login_attempts INT          NOT NULL DEFAULT 0,
    locked_until          TIMESTAMPTZ,
    last_login_at         TIMESTAMPTZ,
    is_active             BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at            TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at            TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);
CREATE INDEX idx_users_company ON users(company_id);

-- 12. Role Assignments (RBAC + Scope)
CREATE TABLE role_assignments (
    id                  UUID PRIMARY KEY,
    company_id          UUID        NOT NULL REFERENCES companies(id) ON DELETE CASCADE,
    user_id             UUID        NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    role_id             UUID        NOT NULL REFERENCES roles(id) ON DELETE CASCADE,
    scope_branch_id     UUID        REFERENCES branches(id) ON DELETE SET NULL,
    scope_department_id UUID        REFERENCES departments(id) ON DELETE SET NULL,
    assigned_at         TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    assigned_by         UUID
);
CREATE INDEX idx_role_assignments_user ON role_assignments(company_id, user_id);

-- 13. Rotating Refresh Tokens & Active Sessions
CREATE TABLE refresh_tokens (
    id          UUID PRIMARY KEY,
    company_id  UUID         NOT NULL REFERENCES companies(id) ON DELETE CASCADE,
    user_id     UUID         NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    token_hash  VARCHAR(128) NOT NULL UNIQUE,
    family_id   UUID         NOT NULL,
    device_info VARCHAR(255),
    ip_address  VARCHAR(64),
    expires_at  TIMESTAMPTZ  NOT NULL,
    revoked_at  TIMESTAMPTZ,
    created_at  TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);
CREATE INDEX idx_refresh_tokens_user ON refresh_tokens(user_id);

CREATE TABLE user_sessions (
    id           UUID PRIMARY KEY,
    company_id   UUID         NOT NULL REFERENCES companies(id) ON DELETE CASCADE,
    user_id      UUID         NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    session_id   UUID         NOT NULL UNIQUE,
    device_name  VARCHAR(180) NOT NULL,
    ip_address   VARCHAR(64),
    user_agent   VARCHAR(300),
    last_seen_at TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    revoked      BOOLEAN      NOT NULL DEFAULT FALSE,
    created_at   TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);
CREATE INDEX idx_user_sessions_user ON user_sessions(company_id, user_id);

-- 14. Immutable Hash-Chained Audit Log
CREATE TABLE audit_logs (
    id             UUID PRIMARY KEY,
    company_id     UUID         NOT NULL REFERENCES companies(id) ON DELETE CASCADE,
    sequence_no    BIGINT       NOT NULL,
    actor_user_id  UUID,
    actor_email    VARCHAR(180) NOT NULL,
    actor_role     VARCHAR(64)  NOT NULL,
    action         VARCHAR(96)  NOT NULL,
    resource_type  VARCHAR(64)  NOT NULL,
    resource_id    VARCHAR(96),
    summary        VARCHAR(512) NOT NULL,
    ip_address     VARCHAR(64),
    user_agent     VARCHAR(300),
    correlation_id VARCHAR(64),
    before_state   TEXT,
    after_state    TEXT,
    prev_hash      VARCHAR(64)  NOT NULL,
    entry_hash     VARCHAR(64)  NOT NULL,
    occurred_at    TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_audit_company_seq UNIQUE (company_id, sequence_no)
);
CREATE INDEX idx_audit_company_time ON audit_logs(company_id, occurred_at DESC);
CREATE INDEX idx_audit_resource ON audit_logs(company_id, resource_type, resource_id);
