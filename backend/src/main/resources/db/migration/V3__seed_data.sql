-- NEXORA HR - Realistic Seed Data (PostgreSQL 16)
-- Tenant 1: Lanka Prime Holdings (Sri Lanka HQ: 3 branches, plus UK & AU country entities, 120 employees)
-- Tenant 2: Apex Global Logistics (Second isolated tenant for cross-tenant verification)
-- No real personal data; all records are realistic synthetic test data.

SET LOCAL app.rls_bypass = 'true';

DO $$
DECLARE
    -- Tenant IDs
    c_lanka UUID := '11111111-1111-1111-1111-111111111111';
    c_apex  UUID := '22222222-2222-2222-2222-222222222222';

    -- Country Entities (Lanka Prime)
    ce_lk UUID := '11111111-2222-3333-4444-000000000001';
    ce_gb UUID := '11111111-2222-3333-4444-000000000002';
    ce_au UUID := '11111111-2222-3333-4444-000000000003';
    -- Country Entity (Apex)
    ce_apex_lk UUID := '22222222-2222-3333-4444-000000000001';

    -- Branches (Lanka Prime)
    br_cmb UUID := '11111111-3333-4444-5555-000000000001';
    br_kdy UUID := '11111111-3333-4444-5555-000000000002';
    br_gll UUID := '11111111-3333-4444-5555-000000000003';
    br_lon UUID := '11111111-3333-4444-5555-000000000004';
    br_syd UUID := '11111111-3333-4444-5555-000000000005';
    -- Branch (Apex)
    br_apex_cmb UUID := '22222222-3333-4444-5555-000000000001';

    -- Departments (Lanka Prime)
    dp_exec UUID := '11111111-4444-5555-6666-000000000001';
    dp_eng  UUID := '11111111-4444-5555-6666-000000000002';
    dp_hr   UUID := '11111111-4444-5555-6666-000000000003';
    dp_fin  UUID := '11111111-4444-5555-6666-000000000004';
    dp_ops  UUID := '11111111-4444-5555-6666-000000000005';
    dp_sls  UUID := '11111111-4444-5555-6666-000000000006';
    -- Department (Apex)
    dp_apex_ops UUID := '22222222-4444-5555-6666-000000000001';

    -- Teams (Lanka Prime)
    tm_plat UUID := '11111111-5555-6666-7777-000000000001';
    tm_ai   UUID := '11111111-5555-6666-7777-000000000002';
    tm_ppl  UUID := '11111111-5555-6666-7777-000000000003';
    tm_pay  UUID := '11111111-5555-6666-7777-000000000004';
    tm_cust UUID := '11111111-5555-6666-7777-000000000005';
    tm_ent  UUID := '11111111-5555-6666-7777-000000000006';

    -- Key Employees
    emp_ceo  UUID := '11111111-6666-7777-8888-000000000001';
    emp_hr   UUID := '11111111-6666-7777-8888-000000000002';
    emp_fin  UUID := '11111111-6666-7777-8888-000000000003';
    emp_eng  UUID := '11111111-6666-7777-8888-000000000004';
    emp_tl   UUID := '11111111-6666-7777-8888-000000000005';
    emp_std  UUID := '11111111-6666-7777-8888-000000000006';
    emp_aud  UUID := '11111111-6666-7777-8888-000000000007';
    emp_apex UUID := '22222222-6666-7777-8888-000000000001';

    -- Roles (Lanka Prime)
    r_super  UUID := '11111111-7777-8888-9999-000000000001';
    r_cadmin UUID := '11111111-7777-8888-9999-000000000002';
    r_hr     UUID := '11111111-7777-8888-9999-000000000003';
    r_fin    UUID := '11111111-7777-8888-9999-000000000004';
    r_dept   UUID := '11111111-7777-8888-9999-000000000005';
    r_tl     UUID := '11111111-7777-8888-9999-000000000006';
    r_emp    UUID := '11111111-7777-8888-9999-000000000007';
    r_aud    UUID := '11111111-7777-8888-9999-000000000008';

    -- Role (Apex)
    r_apex_admin UUID := '22222222-7777-8888-9999-000000000002';

    -- Password hash for "Nexora@2026!" (BCrypt cost 10)
    pw_hash TEXT := '$2a$10$fm1bSPiQKm3TDSLmFPUI0uFxwA568cZ/vpo6VCRtYpEroK19JbAmW';

    -- Loop variables for 120 Lanka Prime employees
    i INT;
    v_emp_id UUID;
    v_ce_id UUID;
    v_br_id UUID;
    v_dp_id UUID;
    v_tm_id UUID;
    v_mgr_id UUID;
    v_curr VARCHAR(3);
    v_salary BIGINT;
    v_status VARCHAR(24);
    v_mode VARCHAR(24);
    v_first TEXT;
    v_last TEXT;
    v_desig TEXT;
    v_code TEXT;
    v_email TEXT;

    first_names TEXT[] := ARRAY[
        'Nimali','Kasun','Dilshan','Tharushi','Kavinda','Sachini','Ravindu','Amaya','Dineth','Hashini',
        'Chathura','Ishara','Sahan','Nethmi','Pasindu','Madushani','Nuwan','Sewwandi','Ashan','Hiruni',
        'Praveen','Malshi','Dinesh','Sanduni','Harsha','Oshadi','Ruwan','Thilini','Shehan','Anushka',
        'Oliver','Charlotte','Liam','Amelia'
    ];
    last_names TEXT[] := ARRAY[
        'Perera','Fernando','Silva','Jayawardena','Wickramasinghe','Bandara','Senanayake','Dissanayake',
        'Rajapaksa','Karunaratne','Gunasekara','Ratnayake','Herath','Ranasinghe','De Mel','Wijesinghe',
        'Liyanage','Samaraweera','Abeysekera','Mendis','Gunawardena','Ekanayake','Pathirana','Weerasinghe',
        'Taylor','Bennett','Hughes','Mitchell'
    ];
    designations TEXT[] := ARRAY[
        'Senior Software Engineer','Software Engineer','People Operations Partner','Financial Analyst',
        'Operations Coordinator','Enterprise Account Executive','QA Automation Engineer','Product Designer',
        'Platform Architect','Payroll Specialist','Customer Success Lead','Data Engineer'
    ];
BEGIN
    -- Companies
    INSERT INTO companies (id, code, name, legal_name, plan_tier, primary_color, accent_color, default_locale, default_currency)
    VALUES
        (c_lanka, 'LANKA-PRIME', 'Lanka Prime Holdings', 'Lanka Prime Holdings (Pvt) Ltd', 'ENTERPRISE', '#5B4BFF', '#06B6D4', 'en', 'LKR'),
        (c_apex,  'APEX-LOG',    'Apex Global Logistics', 'Apex Global Logistics PLC',      'BUSINESS',   '#0F766E', '#F59E0B', 'en', 'LKR');

    -- Country Entities
    INSERT INTO country_entities (id, company_id, country_code, name, registration_number, currency_code, timezone, default_language)
    VALUES
        (ce_lk, c_lanka, 'LK', 'Lanka Prime Sri Lanka', 'PV-00248192', 'LKR', 'Asia/Colombo', 'en'),
        (ce_gb, c_lanka, 'GB', 'Lanka Prime UK Ltd',    'UK-14829104', 'GBP', 'Europe/London', 'en'),
        (ce_au, c_lanka, 'AU', 'Lanka Prime ANZ Pty',   'ACN-649201831','AUD', 'Australia/Sydney', 'en'),
        (ce_apex_lk, c_apex, 'LK', 'Apex Logistics Sri Lanka', 'PQ-00912831', 'LKR', 'Asia/Colombo', 'en');

    -- Branches
    INSERT INTO branches (id, company_id, country_entity_id, code, name, city, address, timezone, is_headquarters)
    VALUES
        (br_cmb, c_lanka, ce_lk, 'CMB-HQ',  'Colombo World Trade HQ', 'Colombo', 'Level 24, East Tower, WTC, Colombo 01', 'Asia/Colombo', TRUE),
        (br_kdy, c_lanka, ce_lk, 'KDY-HUB', 'Kandy Regional Hub',     'Kandy',   '42 Peradeniya Road, Kandy',             'Asia/Colombo', FALSE),
        (br_gll, c_lanka, ce_lk, 'GLL-TEC', 'Galle Tech Center',      'Galle',   '18 Wakwella Tech Park, Galle',          'Asia/Colombo', FALSE),
        (br_lon, c_lanka, ce_gb, 'LON-EC2', 'London Bishopsgate',     'London',  '100 Bishopsgate, London EC2N 4AG',      'Europe/London', FALSE),
        (br_syd, c_lanka, ce_au, 'SYD-CBD', 'Sydney Barangaroo',      'Sydney',  'Tower Two, Barangaroo NSW 2000',        'Australia/Sydney', FALSE),
        (br_apex_cmb, c_apex, ce_apex_lk, 'APX-CMB', 'Apex Colombo Port Hub', 'Colombo', '15 Marine Drive, Colombo 03', 'Asia/Colombo', TRUE);

    -- Departments
    INSERT INTO departments (id, company_id, branch_id, code, name, cost_center)
    VALUES
        (dp_exec, c_lanka, br_cmb, 'EXEC', 'Executive Leadership', 'CC-100'),
        (dp_eng,  c_lanka, br_cmb, 'ENG',  'Platform Engineering', 'CC-200'),
        (dp_hr,   c_lanka, br_cmb, 'PPL',  'People & Culture',     'CC-300'),
        (dp_fin,  c_lanka, br_cmb, 'FIN',  'Finance & Statutory',  'CC-400'),
        (dp_ops,  c_lanka, br_kdy, 'OPS',  'Regional Operations',  'CC-500'),
        (dp_sls,  c_lanka, br_gll, 'SLS',  'Global Growth & Sales','CC-600'),
        (dp_apex_ops, c_apex, br_apex_cmb, 'AOPS', 'Freight Operations', 'APX-100');

    -- Teams
    INSERT INTO teams (id, company_id, department_id, code, name)
    VALUES
        (tm_plat, c_lanka, dp_eng, 'ENG-CORE', 'Core Platform Squad'),
        (tm_ai,   c_lanka, dp_eng, 'ENG-AI',   'Applied AI Squad'),
        (tm_ppl,  c_lanka, dp_hr,  'PPL-OPS',  'People Operations'),
        (tm_pay,  c_lanka, dp_fin, 'FIN-PAY',  'Payroll & Treasury'),
        (tm_cust, c_lanka, dp_ops, 'OPS-CS',   'Client Delivery'),
        (tm_ent,  c_lanka, dp_sls, 'SLS-ENT',  'Enterprise Accounts');

    -- Permissions Catalog
    INSERT INTO permissions (id, code, module, resource, action, description) VALUES
        ('00000000-0000-0000-0001-000000000001', 'dashboard.executive.read', 'platform', 'dashboard', 'read', 'View executive workforce dashboard'),
        ('00000000-0000-0000-0001-000000000002', 'org.structure.read',       'platform', 'org',       'read', 'View companies, country entities, branches, departments and teams'),
        ('00000000-0000-0000-0001-000000000003', 'org.structure.write',      'platform', 'org',       'write','Create or update branches, departments and teams'),
        ('00000000-0000-0000-0001-000000000004', 'company.settings.write',   'platform', 'company',   'write','Update company profile and branding'),
        ('00000000-0000-0000-0001-000000000005', 'employee.profile.read',    'employee', 'profile',   'read', 'View employee profiles within authorized scope'),
        ('00000000-0000-0000-0001-000000000006', 'employee.profile.write',   'employee', 'profile',   'write','Create and edit employee profiles and onboarding tasks'),
        ('00000000-0000-0000-0001-000000000007', 'employee.salary.read',     'employee', 'salary',    'read', 'View unmasked employee salary compensation'),
        ('00000000-0000-0000-0001-000000000008', 'employee.bank.read',       'employee', 'bank',      'read', 'View unmasked bank account and national ID fields'),
        ('00000000-0000-0000-0001-000000000009', 'employee.bulk.import',     'employee', 'bulk',      'import','Bulk import or export employee CSV data'),
        ('00000000-0000-0000-0001-000000000010', 'rbac.role.read',           'platform', 'role',      'read', 'View roles and permission matrix'),
        ('00000000-0000-0000-0001-000000000011', 'rbac.role.manage',         'platform', 'role',      'manage','Manage custom roles, permissions and role assignments'),
        ('00000000-0000-0000-0001-000000000012', 'audit.log.read',           'compliance','audit',    'read', 'View immutable audit logs and verify hash chain'),
        ('00000000-0000-0000-0001-000000000013', 'audit.log.export',         'compliance','audit',    'export','Export audit evidence for compliance');

    -- System Roles for Lanka Prime
    INSERT INTO roles (id, company_id, code, name, description, scope_type, is_system) VALUES
        (r_super,  c_lanka, 'SUPER_ADMIN',        'Super Admin',        'Platform-wide administration',                      'COMPANY',    TRUE),
        (r_cadmin, c_lanka, 'COMPANY_ADMIN',      'Company Admin',      'Full company configuration, RBAC and HR oversight', 'COMPANY',    TRUE),
        (r_hr,     c_lanka, 'HR_MANAGER',         'HR Manager',         'Full people operations, onboarding and org updates',  'COMPANY',    TRUE),
        (r_fin,    c_lanka, 'FINANCE_MANAGER',    'Finance Manager',    'Compensation, bank details and financial audit',    'COMPANY',    TRUE),
        (r_dept,   c_lanka, 'DEPARTMENT_MANAGER', 'Department Manager', 'Department-scoped people oversight',                'DEPARTMENT', TRUE),
        (r_tl,     c_lanka, 'TEAM_LEADER',        'Team Leader',        'Direct reports and team view',                      'TEAM',       TRUE),
        (r_emp,    c_lanka, 'EMPLOYEE',           'Employee',           'Self-service profile and company directory',        'SELF',       TRUE),
        (r_aud,    c_lanka, 'AUDITOR',            'Auditor',            'Read-only compliance and immutable audit workspace', 'COMPANY',    TRUE),
        (r_apex_admin, c_apex, 'COMPANY_ADMIN',   'Company Admin',      'Apex Logistics tenant admin',                       'COMPANY',    TRUE);

    -- Role-Permission grants
    -- Super Admin & Company Admin get all permissions
    INSERT INTO role_permissions (role_id, permission_id)
    SELECT r_super, id FROM permissions;

    INSERT INTO role_permissions (role_id, permission_id)
    SELECT r_cadmin, id FROM permissions;

    INSERT INTO role_permissions (role_id, permission_id)
    SELECT r_apex_admin, id FROM permissions;

    -- HR Manager
    INSERT INTO role_permissions (role_id, permission_id)
    SELECT r_hr, id FROM permissions WHERE code IN (
        'dashboard.executive.read','org.structure.read','org.structure.write',
        'employee.profile.read','employee.profile.write','employee.salary.read',
        'employee.bank.read','employee.bulk.import','rbac.role.read','audit.log.read'
    );

    -- Finance Manager
    INSERT INTO role_permissions (role_id, permission_id)
    SELECT r_fin, id FROM permissions WHERE code IN (
        'dashboard.executive.read','org.structure.read',
        'employee.profile.read','employee.salary.read','employee.bank.read','audit.log.read'
    );

    -- Department Manager & Team Leader
    INSERT INTO role_permissions (role_id, permission_id)
    SELECT r_dept, id FROM permissions WHERE code IN ('dashboard.executive.read','org.structure.read','employee.profile.read');

    INSERT INTO role_permissions (role_id, permission_id)
    SELECT r_tl, id FROM permissions WHERE code IN ('org.structure.read','employee.profile.read');

    -- Employee (self-scoped)
    INSERT INTO role_permissions (role_id, permission_id)
    SELECT r_emp, id FROM permissions WHERE code IN ('org.structure.read','employee.profile.read');

    -- Auditor (read-only + export)
    INSERT INTO role_permissions (role_id, permission_id)
    SELECT r_aud, id FROM permissions WHERE code IN (
        'dashboard.executive.read','org.structure.read','employee.profile.read',
        'rbac.role.read','audit.log.read','audit.log.export'
    );

    -- Leadership & Core Persona Employees (1..7)
    INSERT INTO employees (id, company_id, country_entity_id, branch_id, department_id, team_id, manager_id, employee_code, first_name, last_name, full_name, work_email, phone, emergency_contact_name, emergency_contact_phone, national_id_last4, designation, employment_type, status, join_date, base_salary_minor, salary_currency, bank_name, bank_branch, bank_account_last4, work_location_mode, skills_json, qualifications_json)
    VALUES
        (emp_ceo, c_lanka, ce_lk, br_cmb, dp_exec, NULL, NULL, 'LPH-0001', 'Rohan', 'Wijeratne', 'Rohan Wijeratne', 'rohan.wijeratne@lankaprime.lk', '+94 77 100 0001', 'Malini Wijeratne', '+94 77 200 0001', '4812', 'Chief Executive Officer', 'FULL_TIME', 'ACTIVE', '2020-01-15', 185000000, 'LKR', 'Commercial Bank', 'Colombo Fort', '8812', 'HYBRID', '["Corporate Strategy","M&A","Governance"]', '["MBA - INSEAD","BSc Engineering - Moratuwa"]'),
        (emp_hr,  c_lanka, ce_lk, br_cmb, dp_hr,   tm_ppl, emp_ceo, 'LPH-0002', 'Nimali', 'Perera', 'Nimali Perera', 'nimali.perera@lankaprime.lk', '+94 77 100 0002', 'Suresh Perera', '+94 77 200 0002', '9120', 'VP of People & Culture', 'FULL_TIME', 'ACTIVE', '2020-03-01', 92000000, 'LKR', 'Hatton National Bank', 'World Trade Center', '4409', 'HYBRID', '["People Analytics","Employment Law","HRIS"]', '["CIPD Level 7","BBA HRM - Colombo"]'),
        (emp_fin, c_lanka, ce_lk, br_cmb, dp_fin,  tm_pay, emp_ceo, 'LPH-0003', 'Arjuna', 'Fernando', 'Arjuna Fernando', 'arjuna.fernando@lankaprime.lk', '+94 77 100 0003', 'Dilani Fernando', '+94 77 200 0003', '3341', 'Director of Finance', 'FULL_TIME', 'ACTIVE', '2020-04-10', 110000000, 'LKR', 'Sampath Bank', 'Head Office', '7721', 'ONSITE', '["IFRS","APIT & Statutory Tax","Treasury"]', '["FCA Sri Lanka","CIMA"]'),
        (emp_eng, c_lanka, ce_lk, br_cmb, dp_eng,  tm_plat, emp_ceo, 'LPH-0004', 'Kavinda', 'Silva', 'Kavinda Silva', 'kavinda.silva@lankaprime.lk', '+94 77 100 0004', 'Nadeesha Silva', '+94 77 200 0004', '6519', 'VP of Engineering', 'FULL_TIME', 'ACTIVE', '2021-01-05', 125000000, 'LKR', 'Nations Trust Bank', 'Crescat', '1920', 'HYBRID', '["Distributed Systems","Java 21","Cloud Architecture"]', '["MSc CS - Imperial College","BSc CSE - Moratuwa"]'),
        (emp_tl,  c_lanka, ce_lk, br_gll, dp_eng,  tm_ai,  emp_eng, 'LPH-0005', 'Tharushi', 'Jayawardena', 'Tharushi Jayawardena', 'tharushi.j@lankaprime.lk', '+94 77 100 0005', 'Lalith Jayawardena', '+94 77 200 0005', '7743', 'Engineering Team Lead', 'FULL_TIME', 'ACTIVE', '2022-02-14', 68000000, 'LKR', 'Commercial Bank', 'Galle Main', '3318', 'HYBRID', '["React","TypeScript","AI Systems"]', '["BSc Computer Science - UCSC"]'),
        (emp_std, c_lanka, ce_lk, br_kdy, dp_ops,  tm_cust, emp_hr, 'LPH-0006', 'Dilshan', 'Bandara', 'Dilshan Bandara', 'dilshan.bandara@lankaprime.lk', '+94 77 100 0006', 'Kumari Bandara', '+94 77 200 0006', '5501', 'Regional Operations Specialist', 'FULL_TIME', 'ACTIVE', '2023-06-01', 28500000, 'LKR', 'Bank of Ceylon', 'Kandy Super', '9042', 'ONSITE', '["Operations","Lean Six Sigma","Client Delivery"]', '["BSc Management - Peradeniya"]'),
        (emp_aud, c_lanka, ce_lk, br_cmb, dp_fin,  NULL, emp_ceo, 'LPH-0007', 'Chathura', 'Senanayake', 'Chathura Senanayake', 'auditor@lankaprime.lk', '+94 77 100 0007', 'Anoma Senanayake', '+94 77 200 0007', '1189', 'Internal Compliance Auditor', 'FULL_TIME', 'ACTIVE', '2022-09-01', 54000000, 'LKR', 'Commercial Bank', 'Colombo 03', '6120', 'HYBRID', '["ISO 27001","PDPA Compliance","Audit"]', '["ACA","CISA"]');

    -- Remaining 113 Lanka Prime employees (8..120) across LK (Colombo, Kandy, Galle), GB (London), AU (Sydney)
    FOR i IN 8..120 LOOP
        v_emp_id := uuid_generate_v4();
        v_code := 'LPH-' || LPAD(i::TEXT, 4, '0');

        IF i <= 98 THEN
            v_ce_id := ce_lk;
            v_curr := 'LKR';
            v_salary := (180000 + ((i * 17321) % 450000)) * 100;
            IF i % 3 = 0 THEN
                v_br_id := br_kdy;
                v_dp_id := dp_ops;
                v_tm_id := tm_cust;
                v_mgr_id := emp_std;
            ELSIF i % 3 = 1 THEN
                v_br_id := br_gll;
                v_dp_id := dp_eng;
                v_tm_id := tm_ai;
                v_mgr_id := emp_tl;
            ELSE
                v_br_id := br_cmb;
                IF i % 4 = 0 THEN v_dp_id := dp_fin; v_tm_id := tm_pay; v_mgr_id := emp_fin;
                ELSIF i % 4 = 2 THEN v_dp_id := dp_hr; v_tm_id := tm_ppl; v_mgr_id := emp_hr;
                ELSE v_dp_id := dp_eng; v_tm_id := tm_plat; v_mgr_id := emp_eng;
                END IF;
            END IF;
        ELSIF i <= 110 THEN
            v_ce_id := ce_gb;
            v_br_id := br_lon;
            v_dp_id := dp_sls;
            v_tm_id := tm_ent;
            v_mgr_id := emp_ceo;
            v_curr := 'GBP';
            v_salary := (4200 + ((i * 310) % 4800)) * 100;
        ELSE
            v_ce_id := ce_au;
            v_br_id := br_syd;
            v_dp_id := dp_sls;
            v_tm_id := tm_ent;
            v_mgr_id := emp_ceo;
            v_curr := 'AUD';
            v_salary := (7500 + ((i * 420) % 6000)) * 100;
        END IF;

        IF i > 114 THEN v_status := 'PROBATION';
        ELSIF i IN (42, 77) THEN v_status := 'ON_LEAVE';
        ELSIF i = 109 THEN v_status := 'NOTICE_PERIOD';
        ELSE v_status := 'ACTIVE';
        END IF;

        IF i % 3 = 0 THEN v_mode := 'ONSITE';
        ELSIF i % 3 = 1 THEN v_mode := 'HYBRID';
        ELSE v_mode := 'REMOTE';
        END IF;

        v_first := first_names[1 + ((i * 7) % array_length(first_names, 1))];
        v_last := last_names[1 + ((i * 11) % array_length(last_names, 1))];
        v_desig := designations[1 + (i % array_length(designations, 1))];
        v_email := lower(v_first) || '.' || lower(replace(v_last, ' ', '')) || '.' || i || '@lankaprime.lk';

        INSERT INTO employees (
            id, company_id, country_entity_id, branch_id, department_id, team_id, manager_id,
            employee_code, first_name, last_name, full_name, work_email, phone,
            national_id_last4, designation, employment_type, status, join_date,
            base_salary_minor, salary_currency, bank_name, bank_branch, bank_account_last4,
            work_location_mode, skills_json, qualifications_json
        ) VALUES (
            v_emp_id, c_lanka, v_ce_id, v_br_id, v_dp_id, v_tm_id, v_mgr_id,
            v_code, v_first, v_last, v_first || ' ' || v_last, v_email, '+94 77 ' || (1000000 + i),
            LPAD(((1000 + i * 19) % 9999)::TEXT, 4, '0'), v_desig, 'FULL_TIME', v_status,
            DATE '2021-01-10' + ((i * 13) % 1400),
            v_salary, v_curr,
            CASE WHEN v_curr = 'LKR' THEN 'Commercial Bank' WHEN v_curr = 'GBP' THEN 'HSBC UK' ELSE 'Commonwealth Bank' END,
            'Main Branch',
            LPAD(((2000 + i * 29) % 9999)::TEXT, 4, '0'),
            v_mode,
            '["Domain Excellence","Collaboration","Agile Delivery"]',
            '["Bachelor Degree"]'
        );

        INSERT INTO employment_records (id, company_id, employee_id, event_type, effective_date, title, description)
        VALUES (
            uuid_generate_v4(), c_lanka, v_emp_id, 'HIRED',
            DATE '2021-01-10' + ((i * 13) % 1400),
            'Joined as ' || v_desig,
            'Initial appointment at Lanka Prime Holdings'
        );
    END LOOP;

    -- Apex Global Logistics sample employee (Tenant 2)
    INSERT INTO employees (id, company_id, country_entity_id, branch_id, department_id, employee_code, first_name, last_name, full_name, work_email, designation, employment_type, status, join_date, base_salary_minor, salary_currency, bank_name, bank_account_last4)
    VALUES (emp_apex, c_apex, ce_apex_lk, br_apex_cmb, dp_apex_ops, 'APX-0001', 'Saman', 'Ratnayake', 'Saman Ratnayake', 'admin@apexlogistics.lk', 'Head of Logistics', 'FULL_TIME', 'ACTIVE', '2021-05-01', 78000000, 'LKR', 'Sampath Bank', '4512');

    -- Update department heads
    UPDATE departments SET head_employee_id = emp_ceo WHERE id = dp_exec;
    UPDATE departments SET head_employee_id = emp_eng WHERE id = dp_eng;
    UPDATE departments SET head_employee_id = emp_hr  WHERE id = dp_hr;
    UPDATE departments SET head_employee_id = emp_fin WHERE id = dp_fin;
    UPDATE departments SET head_employee_id = emp_std WHERE id = dp_ops;

    -- Onboarding tasks for probation employees
    INSERT INTO onboarding_tasks (id, company_id, employee_id, title, category, assigned_role, due_date, completed)
    SELECT uuid_generate_v4(), c_lanka, id, 'Verify National ID & Tax Declarations', 'COMPLIANCE', 'HR_MANAGER', join_date + 7, FALSE
    FROM employees WHERE company_id = c_lanka AND status = 'PROBATION';

    INSERT INTO onboarding_tasks (id, company_id, employee_id, title, category, assigned_role, due_date, completed)
    SELECT uuid_generate_v4(), c_lanka, id, 'Provision Laptop, SSO & Security Keys', 'IT_ACCESS', 'COMPANY_ADMIN', join_date + 3, TRUE
    FROM employees WHERE company_id = c_lanka AND status = 'PROBATION';

    -- Users
    INSERT INTO users (id, company_id, employee_id, email, password_hash, full_name, preferred_locale) VALUES
        ('11111111-8888-9999-0000-000000000001', c_lanka, emp_ceo, 'admin@lankaprime.lk',     pw_hash, 'Rohan Wijeratne',     'en'),
        ('11111111-8888-9999-0000-000000000002', c_lanka, emp_hr,  'hr@lankaprime.lk',        pw_hash, 'Nimali Perera',       'en'),
        ('11111111-8888-9999-0000-000000000003', c_lanka, emp_fin, 'finance@lankaprime.lk',   pw_hash, 'Arjuna Fernando',     'en'),
        ('11111111-8888-9999-0000-000000000004', c_lanka, emp_eng, 'eng.lead@lankaprime.lk',  pw_hash, 'Kavinda Silva',       'en'),
        ('11111111-8888-9999-0000-000000000005', c_lanka, emp_tl,  'team.lead@lankaprime.lk', pw_hash, 'Tharushi Jayawardena','en'),
        ('11111111-8888-9999-0000-000000000006', c_lanka, emp_std, 'employee@lankaprime.lk',  pw_hash, 'Dilshan Bandara',     'en'),
        ('11111111-8888-9999-0000-000000000007', c_lanka, emp_aud, 'auditor@lankaprime.lk',   pw_hash, 'Chathura Senanayake', 'en'),
        ('22222222-8888-9999-0000-000000000001', c_apex,  emp_apex,'admin@apexlogistics.lk', pw_hash, 'Saman Ratnayake',     'en');

    -- Role Assignments
    INSERT INTO role_assignments (id, company_id, user_id, role_id, scope_branch_id, scope_department_id) VALUES
        (uuid_generate_v4(), c_lanka, '11111111-8888-9999-0000-000000000001', r_cadmin, NULL, NULL),
        (uuid_generate_v4(), c_lanka, '11111111-8888-9999-0000-000000000002', r_hr,     NULL, NULL),
        (uuid_generate_v4(), c_lanka, '11111111-8888-9999-0000-000000000003', r_fin,    NULL, NULL),
        (uuid_generate_v4(), c_lanka, '11111111-8888-9999-0000-000000000004', r_dept,   NULL, dp_eng),
        (uuid_generate_v4(), c_lanka, '11111111-8888-9999-0000-000000000005', r_tl,     NULL, dp_eng),
        (uuid_generate_v4(), c_lanka, '11111111-8888-9999-0000-000000000006', r_emp,    NULL, NULL),
        (uuid_generate_v4(), c_lanka, '11111111-8888-9999-0000-000000000007', r_aud,    NULL, NULL),
        (uuid_generate_v4(), c_apex,  '22222222-8888-9999-0000-000000000001', r_apex_admin, NULL, NULL);

    -- Genesis Audit Log entry per tenant
    INSERT INTO audit_logs (id, company_id, sequence_no, actor_email, actor_role, action, resource_type, resource_id, summary, prev_hash, entry_hash, occurred_at)
    VALUES
        (uuid_generate_v4(), c_lanka, 1, 'system@nexora.hr', 'SYSTEM', 'TENANT_INITIALIZED', 'COMPANY', c_lanka::TEXT, 'Initialized Lanka Prime Holdings multi-country workforce foundation', '0000000000000000000000000000000000000000000000000000000000000000', encode(digest('1|system@nexora.hr|TENANT_INITIALIZED|' || c_lanka::TEXT, 'sha256'), 'hex'), NOW()),
        (uuid_generate_v4(), c_apex,  1, 'system@nexora.hr', 'SYSTEM', 'TENANT_INITIALIZED', 'COMPANY', c_apex::TEXT,  'Initialized Apex Global Logistics workforce foundation', '0000000000000000000000000000000000000000000000000000000000000000', encode(digest('1|system@nexora.hr|TENANT_INITIALIZED|' || c_apex::TEXT, 'sha256'), 'hex'), NOW());
END $$;
