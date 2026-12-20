-- NEXORA HR - PostgreSQL Row-Level Security (RLS) Tenant Isolation
-- Enforced in addition to Hibernate @Filter("tenantFilter").
-- Application sets `SET LOCAL app.current_tenant_id = '<uuid>'` per tenant transaction,
-- or `SET LOCAL app.rls_bypass = 'true'` strictly for pre-auth email lookup.

ALTER TABLE country_entities ENABLE ROW LEVEL SECURITY;
ALTER TABLE branches ENABLE ROW LEVEL SECURITY;
ALTER TABLE departments ENABLE ROW LEVEL SECURITY;
ALTER TABLE teams ENABLE ROW LEVEL SECURITY;
ALTER TABLE roles ENABLE ROW LEVEL SECURITY;
ALTER TABLE employees ENABLE ROW LEVEL SECURITY;
ALTER TABLE employment_records ENABLE ROW LEVEL SECURITY;
ALTER TABLE onboarding_tasks ENABLE ROW LEVEL SECURITY;
ALTER TABLE users ENABLE ROW LEVEL SECURITY;
ALTER TABLE role_assignments ENABLE ROW LEVEL SECURITY;
ALTER TABLE refresh_tokens ENABLE ROW LEVEL SECURITY;
ALTER TABLE user_sessions ENABLE ROW LEVEL SECURITY;
ALTER TABLE audit_logs ENABLE ROW LEVEL SECURITY;

CREATE POLICY tenant_isolation_country_entities ON country_entities
    USING (
        current_setting('app.rls_bypass', true) = 'true'
        OR company_id = NULLIF(current_setting('app.current_tenant_id', true), '')::uuid
    );

CREATE POLICY tenant_isolation_branches ON branches
    USING (
        current_setting('app.rls_bypass', true) = 'true'
        OR company_id = NULLIF(current_setting('app.current_tenant_id', true), '')::uuid
    );

CREATE POLICY tenant_isolation_departments ON departments
    USING (
        current_setting('app.rls_bypass', true) = 'true'
        OR company_id = NULLIF(current_setting('app.current_tenant_id', true), '')::uuid
    );

CREATE POLICY tenant_isolation_teams ON teams
    USING (
        current_setting('app.rls_bypass', true) = 'true'
        OR company_id = NULLIF(current_setting('app.current_tenant_id', true), '')::uuid
    );

CREATE POLICY tenant_isolation_roles ON roles
    USING (
        current_setting('app.rls_bypass', true) = 'true'
        OR company_id = NULLIF(current_setting('app.current_tenant_id', true), '')::uuid
    );

CREATE POLICY tenant_isolation_employees ON employees
    USING (
        current_setting('app.rls_bypass', true) = 'true'
        OR company_id = NULLIF(current_setting('app.current_tenant_id', true), '')::uuid
    );

CREATE POLICY tenant_isolation_employment_records ON employment_records
    USING (
        current_setting('app.rls_bypass', true) = 'true'
        OR company_id = NULLIF(current_setting('app.current_tenant_id', true), '')::uuid
    );

CREATE POLICY tenant_isolation_onboarding_tasks ON onboarding_tasks
    USING (
        current_setting('app.rls_bypass', true) = 'true'
        OR company_id = NULLIF(current_setting('app.current_tenant_id', true), '')::uuid
    );

CREATE POLICY tenant_isolation_users ON users
    USING (
        current_setting('app.rls_bypass', true) = 'true'
        OR company_id = NULLIF(current_setting('app.current_tenant_id', true), '')::uuid
    );

CREATE POLICY tenant_isolation_role_assignments ON role_assignments
    USING (
        current_setting('app.rls_bypass', true) = 'true'
        OR company_id = NULLIF(current_setting('app.current_tenant_id', true), '')::uuid
    );

CREATE POLICY tenant_isolation_refresh_tokens ON refresh_tokens
    USING (
        current_setting('app.rls_bypass', true) = 'true'
        OR company_id = NULLIF(current_setting('app.current_tenant_id', true), '')::uuid
    );

CREATE POLICY tenant_isolation_user_sessions ON user_sessions
    USING (
        current_setting('app.rls_bypass', true) = 'true'
        OR company_id = NULLIF(current_setting('app.current_tenant_id', true), '')::uuid
    );

CREATE POLICY tenant_isolation_audit_logs ON audit_logs
    USING (
        current_setting('app.rls_bypass', true) = 'true'
        OR company_id = NULLIF(current_setting('app.current_tenant_id', true), '')::uuid
    );
