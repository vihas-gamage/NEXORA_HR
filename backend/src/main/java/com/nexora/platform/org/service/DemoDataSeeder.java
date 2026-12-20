package com.nexora.platform.org.service;

import com.nexora.compliance.service.AuditService;
import com.nexora.employee.entity.Employee;
import com.nexora.employee.entity.EmploymentRecord;
import com.nexora.employee.entity.OnboardingTask;
import com.nexora.employee.repository.EmployeeRepository;
import com.nexora.employee.repository.EmploymentRecordRepository;
import com.nexora.employee.repository.OnboardingTaskRepository;
import com.nexora.platform.org.entity.*;
import com.nexora.platform.org.repository.*;
import com.nexora.platform.security.FieldEncryptionService;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.*;

/**
 * Deterministic demo & test data seeder active when nexora.seed.demo-enabled=true (local/H2 and test profiles).
 * Mirrors V3__seed_data.sql with AES-256-GCM encrypted sensitive fields and realistic 120-employee dataset.
 */
@Component
@ConditionalOnProperty(name = "nexora.seed.demo-enabled", havingValue = "true")
public class DemoDataSeeder implements ApplicationRunner {

    public static final UUID LANKA_COMPANY_ID = UUID.fromString("11111111-1111-1111-1111-111111111111");
    public static final UUID APEX_COMPANY_ID  = UUID.fromString("22222222-2222-2222-2222-222222222222");

    private final CompanyRepository companyRepo;
    private final CountryEntityRepository countryRepo;
    private final BranchRepository branchRepo;
    private final DepartmentRepository deptRepo;
    private final TeamRepository teamRepo;
    private final PermissionRepository permRepo;
    private final RoleRepository roleRepo;
    private final EmployeeRepository empRepo;
    private final EmploymentRecordRepository recordRepo;
    private final OnboardingTaskRepository onboardingRepo;
    private final UserAccountRepository userRepo;
    private final RoleAssignmentRepository assignmentRepo;
    private final PasswordEncoder passwordEncoder;
    private final FieldEncryptionService encryptionService;
    private final AuditService auditService;

    public DemoDataSeeder(CompanyRepository companyRepo,
                          CountryEntityRepository countryRepo,
                          BranchRepository branchRepo,
                          DepartmentRepository deptRepo,
                          TeamRepository teamRepo,
                          PermissionRepository permRepo,
                          RoleRepository roleRepo,
                          EmployeeRepository empRepo,
                          EmploymentRecordRepository recordRepo,
                          OnboardingTaskRepository onboardingRepo,
                          UserAccountRepository userRepo,
                          RoleAssignmentRepository assignmentRepo,
                          PasswordEncoder passwordEncoder,
                          FieldEncryptionService encryptionService,
                          AuditService auditService) {
        this.companyRepo = companyRepo;
        this.countryRepo = countryRepo;
        this.branchRepo = branchRepo;
        this.deptRepo = deptRepo;
        this.teamRepo = teamRepo;
        this.permRepo = permRepo;
        this.roleRepo = roleRepo;
        this.empRepo = empRepo;
        this.recordRepo = recordRepo;
        this.onboardingRepo = onboardingRepo;
        this.userRepo = userRepo;
        this.assignmentRepo = assignmentRepo;
        this.passwordEncoder = passwordEncoder;
        this.encryptionService = encryptionService;
        this.auditService = auditService;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (companyRepo.existsById(LANKA_COMPANY_ID)) {
            return;
        }

        // 1. Companies
        Company lanka = createCompany(LANKA_COMPANY_ID, "LANKA-PRIME", "Lanka Prime Holdings", "Lanka Prime Holdings (Pvt) Ltd", "ENTERPRISE", "#5B4BFF", "#06B6D4", "LKR");
        Company apex = createCompany(APEX_COMPANY_ID, "APEX-LOG", "Apex Global Logistics", "Apex Global Logistics PLC", "BUSINESS", "#0F766E", "#F59E0B", "LKR");

        // 2. Country Entities
        CountryEntity ceLk = createCountry(UUID.fromString("11111111-2222-3333-4444-000000000001"), lanka.getId(), "LK", "Lanka Prime Sri Lanka", "PV-00248192", "LKR", "Asia/Colombo");
        CountryEntity ceGb = createCountry(UUID.fromString("11111111-2222-3333-4444-000000000002"), lanka.getId(), "GB", "Lanka Prime UK Ltd", "UK-14829104", "GBP", "Europe/London");
        CountryEntity ceAu = createCountry(UUID.fromString("11111111-2222-3333-4444-000000000003"), lanka.getId(), "AU", "Lanka Prime ANZ Pty", "ACN-649201831", "AUD", "Australia/Sydney");
        CountryEntity ceApexLk = createCountry(UUID.fromString("22222222-2222-3333-4444-000000000001"), apex.getId(), "LK", "Apex Logistics Sri Lanka", "PQ-00912831", "LKR", "Asia/Colombo");

        // 3. Branches
        Branch brCmb = createBranch(UUID.fromString("11111111-3333-4444-5555-000000000001"), lanka.getId(), ceLk.getId(), "CMB-HQ", "Colombo World Trade HQ", "Colombo", "Level 24, East Tower, WTC, Colombo 01", "Asia/Colombo", true);
        Branch brKdy = createBranch(UUID.fromString("11111111-3333-4444-5555-000000000002"), lanka.getId(), ceLk.getId(), "KDY-HUB", "Kandy Regional Hub", "Kandy", "42 Peradeniya Road, Kandy", "Asia/Colombo", false);
        Branch brGll = createBranch(UUID.fromString("11111111-3333-4444-5555-000000000003"), lanka.getId(), ceLk.getId(), "GLL-TEC", "Galle Tech Center", "Galle", "18 Wakwella Tech Park, Galle", "Asia/Colombo", false);
        Branch brLon = createBranch(UUID.fromString("11111111-3333-4444-5555-000000000004"), lanka.getId(), ceGb.getId(), "LON-EC2", "London Bishopsgate", "London", "100 Bishopsgate, London EC2N 4AG", "Europe/London", false);
        Branch brSyd = createBranch(UUID.fromString("11111111-3333-4444-5555-000000000005"), lanka.getId(), ceAu.getId(), "SYD-CBD", "Sydney Barangaroo", "Sydney", "Tower Two, Barangaroo NSW 2000", "Australia/Sydney", false);
        Branch brApexCmb = createBranch(UUID.fromString("22222222-3333-4444-5555-000000000001"), apex.getId(), ceApexLk.getId(), "APX-CMB", "Apex Colombo Port Hub", "Colombo", "15 Marine Drive, Colombo 03", "Asia/Colombo", true);

        // 4. Departments
        Department dpExec = createDept(UUID.fromString("11111111-4444-5555-6666-000000000001"), lanka.getId(), brCmb.getId(), "EXEC", "Executive Leadership", "CC-100");
        Department dpEng  = createDept(UUID.fromString("11111111-4444-5555-6666-000000000002"), lanka.getId(), brCmb.getId(), "ENG", "Platform Engineering", "CC-200");
        Department dpHr   = createDept(UUID.fromString("11111111-4444-5555-6666-000000000003"), lanka.getId(), brCmb.getId(), "PPL", "People & Culture", "CC-300");
        Department dpFin  = createDept(UUID.fromString("11111111-4444-5555-6666-000000000004"), lanka.getId(), brCmb.getId(), "FIN", "Finance & Statutory", "CC-400");
        Department dpOps  = createDept(UUID.fromString("11111111-4444-5555-6666-000000000005"), lanka.getId(), brKdy.getId(), "OPS", "Regional Operations", "CC-500");
        Department dpSls  = createDept(UUID.fromString("11111111-4444-5555-6666-000000000006"), lanka.getId(), brGll.getId(), "SLS", "Global Growth & Sales", "CC-600");
        Department dpApexOps = createDept(UUID.fromString("22222222-4444-5555-6666-000000000001"), apex.getId(), brApexCmb.getId(), "AOPS", "Freight Operations", "APX-100");

        // 5. Teams
        Team tmPlat = createTeam(lanka.getId(), dpEng.getId(), "ENG-CORE", "Core Platform Squad");
        Team tmAi   = createTeam(lanka.getId(), dpEng.getId(), "ENG-AI", "Applied AI Squad");
        Team tmPpl  = createTeam(lanka.getId(), dpHr.getId(), "PPL-OPS", "People Operations");
        Team tmPay  = createTeam(lanka.getId(), dpFin.getId(), "FIN-PAY", "Payroll & Treasury");
        Team tmCust = createTeam(lanka.getId(), dpOps.getId(), "OPS-CS", "Client Delivery");
        Team tmEnt  = createTeam(lanka.getId(), dpSls.getId(), "SLS-ENT", "Enterprise Accounts");

        // 6. Permissions
        Map<String, Permission> pMap = new LinkedHashMap<>();
        List<String[]> permDefs = List.of(
                new String[]{"dashboard.executive.read", "platform", "dashboard", "read", "View executive workforce dashboard"},
                new String[]{"org.structure.read", "platform", "org", "read", "View companies, country entities, branches, departments and teams"},
                new String[]{"org.structure.write", "platform", "org", "write", "Create or update branches, departments and teams"},
                new String[]{"company.settings.write", "platform", "company", "write", "Update company profile and branding"},
                new String[]{"employee.profile.read", "employee", "profile", "read", "View employee profiles within authorized scope"},
                new String[]{"employee.profile.write", "employee", "profile", "write", "Create and edit employee profiles and onboarding tasks"},
                new String[]{"employee.salary.read", "employee", "salary", "read", "View unmasked employee salary compensation"},
                new String[]{"employee.bank.read", "employee", "bank", "read", "View unmasked bank account and national ID fields"},
                new String[]{"employee.bulk.import", "employee", "bulk", "import", "Bulk import or export employee CSV data"},
                new String[]{"rbac.role.read", "platform", "role", "read", "View roles and permission matrix"},
                new String[]{"rbac.role.manage", "platform", "role", "manage", "Manage custom roles, permissions and role assignments"},
                new String[]{"audit.log.read", "compliance", "audit", "read", "View immutable audit logs and verify hash chain"},
                new String[]{"audit.log.export", "compliance", "audit", "export", "Export audit evidence for compliance"}
        );
        for (String[] def : permDefs) {
            Permission p = new Permission();
            p.setId(UUID.randomUUID());
            p.setCode(def[0]);
            p.setModule(def[1]);
            p.setResource(def[2]);
            p.setAction(def[3]);
            p.setDescription(def[4]);
            pMap.put(def[0], permRepo.save(p));
        }

        // 7. Roles
        Role rAdmin = createRole(lanka.getId(), "COMPANY_ADMIN", "Company Admin", "Full company configuration, RBAC and HR oversight", "COMPANY", true, pMap.values());
        Role rHr    = createRole(lanka.getId(), "HR_MANAGER", "HR Manager", "Full people operations, onboarding and org updates", "COMPANY", true,
                pick(pMap, "dashboard.executive.read", "org.structure.read", "org.structure.write", "employee.profile.read", "employee.profile.write", "employee.salary.read", "employee.bank.read", "employee.bulk.import", "rbac.role.read", "audit.log.read"));
        Role rFin   = createRole(lanka.getId(), "FINANCE_MANAGER", "Finance Manager", "Compensation, bank details and financial audit", "COMPANY", true,
                pick(pMap, "dashboard.executive.read", "org.structure.read", "employee.profile.read", "employee.salary.read", "employee.bank.read", "audit.log.read"));
        Role rDept  = createRole(lanka.getId(), "DEPARTMENT_MANAGER", "Department Manager", "Department-scoped people oversight", "DEPARTMENT", true,
                pick(pMap, "dashboard.executive.read", "org.structure.read", "employee.profile.read"));
        Role rTl    = createRole(lanka.getId(), "TEAM_LEADER", "Team Leader", "Direct reports and team view", "TEAM", true,
                pick(pMap, "org.structure.read", "employee.profile.read"));
        Role rEmp   = createRole(lanka.getId(), "EMPLOYEE", "Employee", "Self-service profile and company directory", "SELF", true,
                pick(pMap, "org.structure.read", "employee.profile.read"));
        Role rAud   = createRole(lanka.getId(), "AUDITOR", "Auditor", "Read-only compliance and immutable audit workspace", "COMPANY", true,
                pick(pMap, "dashboard.executive.read", "org.structure.read", "employee.profile.read", "rbac.role.read", "audit.log.read", "audit.log.export"));
        Role rApexAdmin = createRole(apex.getId(), "COMPANY_ADMIN", "Company Admin", "Apex Logistics tenant admin", "COMPANY", true, pMap.values());

        // 8. Core Employees (1..7)
        Employee ceo = createEmployee(UUID.fromString("11111111-6666-7777-8888-000000000001"), lanka.getId(), ceLk.getId(), brCmb.getId(), dpExec.getId(), null, null,
                "LPH-0001", "Rohan", "Wijeratne", "rohan.wijeratne@lankaprime.lk", "Chief Executive Officer", "ACTIVE", LocalDate.of(2020, 1, 15), 185000000L, "LKR", "Commercial Bank", "00112233448812", "197812344812", "HYBRID");
        Employee hr  = createEmployee(UUID.fromString("11111111-6666-7777-8888-000000000002"), lanka.getId(), ceLk.getId(), brCmb.getId(), dpHr.getId(), tmPpl.getId(), ceo.getId(),
                "LPH-0002", "Nimali", "Perera", "nimali.perera@lankaprime.lk", "VP of People & Culture", "ACTIVE", LocalDate.of(2020, 3, 1), 92000000L, "LKR", "Hatton National Bank", "00889911224409", "198654329120", "HYBRID");
        Employee fin = createEmployee(UUID.fromString("11111111-6666-7777-8888-000000000003"), lanka.getId(), ceLk.getId(), brCmb.getId(), dpFin.getId(), tmPay.getId(), ceo.getId(),
                "LPH-0003", "Arjuna", "Fernando", "arjuna.fernando@lankaprime.lk", "Director of Finance", "ACTIVE", LocalDate.of(2020, 4, 10), 110000000L, "LKR", "Sampath Bank", "10020030047721", "198233443341", "ONSITE");
        Employee eng = createEmployee(UUID.fromString("11111111-6666-7777-8888-000000000004"), lanka.getId(), ceLk.getId(), brCmb.getId(), dpEng.getId(), tmPlat.getId(), ceo.getId(),
                "LPH-0004", "Kavinda", "Silva", "kavinda.silva@lankaprime.lk", "VP of Engineering", "ACTIVE", LocalDate.of(2021, 1, 5), 125000000L, "LKR", "Nations Trust Bank", "20030040051920", "198911226519", "HYBRID");
        Employee tl  = createEmployee(UUID.fromString("11111111-6666-7777-8888-000000000005"), lanka.getId(), ceLk.getId(), brGll.getId(), dpEng.getId(), tmAi.getId(), eng.getId(),
                "LPH-0005", "Tharushi", "Jayawardena", "tharushi.j@lankaprime.lk", "Engineering Team Lead", "ACTIVE", LocalDate.of(2022, 2, 14), 68000000L, "LKR", "Commercial Bank", "30040050063318", "199422337743", "HYBRID");
        Employee std = createEmployee(UUID.fromString("11111111-6666-7777-8888-000000000006"), lanka.getId(), ceLk.getId(), brKdy.getId(), dpOps.getId(), tmCust.getId(), hr.getId(),
                "LPH-0006", "Dilshan", "Bandara", "dilshan.bandara@lankaprime.lk", "Regional Operations Specialist", "ACTIVE", LocalDate.of(2023, 6, 1), 28500000L, "LKR", "Bank of Ceylon", "40050060079042", "199612345501", "ONSITE");
        Employee aud = createEmployee(UUID.fromString("11111111-6666-7777-8888-000000000007"), lanka.getId(), ceLk.getId(), brCmb.getId(), dpFin.getId(), null, ceo.getId(),
                "LPH-0007", "Chathura", "Senanayake", "auditor@lankaprime.lk", "Internal Compliance Auditor", "ACTIVE", LocalDate.of(2022, 9, 1), 54000000L, "LKR", "Commercial Bank", "50060070086120", "199044551189", "HYBRID");

        // Remaining 113 Lanka Prime employees (8..120)
        String[] firsts = {"Nimali","Kasun","Dilshan","Tharushi","Kavinda","Sachini","Ravindu","Amaya","Dineth","Hashini","Chathura","Ishara","Sahan","Nethmi","Pasindu","Madushani","Nuwan","Sewwandi","Ashan","Hiruni","Praveen","Malshi","Dinesh","Sanduni","Oliver","Charlotte","Liam","Amelia"};
        String[] lasts = {"Perera","Fernando","Silva","Jayawardena","Wickramasinghe","Bandara","Senanayake","Dissanayake","Rajapaksa","Karunaratne","Gunasekara","Ratnayake","Herath","Ranasinghe","Wijesinghe","Liyanage","Mendis","Taylor","Bennett","Hughes"};
        String[] desigs = {"Senior Software Engineer","Software Engineer","People Operations Partner","Financial Analyst","Operations Coordinator","Enterprise Account Executive","QA Automation Engineer","Product Designer","Platform Architect","Payroll Specialist","Customer Success Lead","Data Engineer"};
        String[] modes = {"ONSITE", "HYBRID", "REMOTE"};

        for (int i = 8; i <= 120; i++) {
            UUID ceId, brId, dpId, tmId, mgrId;
            String curr;
            long sal;
            if (i <= 98) {
                ceId = ceLk.getId();
                curr = "LKR";
                sal = (180000L + ((i * 17321L) % 450000L)) * 100L;
                if (i % 3 == 0) {
                    brId = brKdy.getId(); dpId = dpOps.getId(); tmId = tmCust.getId(); mgrId = std.getId();
                } else if (i % 3 == 1) {
                    brId = brGll.getId(); dpId = dpEng.getId(); tmId = tmAi.getId(); mgrId = tl.getId();
                } else {
                    brId = brCmb.getId();
                    if (i % 4 == 0) { dpId = dpFin.getId(); tmId = tmPay.getId(); mgrId = fin.getId(); }
                    else if (i % 4 == 2) { dpId = dpHr.getId(); tmId = tmPpl.getId(); mgrId = hr.getId(); }
                    else { dpId = dpEng.getId(); tmId = tmPlat.getId(); mgrId = eng.getId(); }
                }
            } else if (i <= 110) {
                ceId = ceGb.getId(); brId = brLon.getId(); dpId = dpSls.getId(); tmId = tmEnt.getId(); mgrId = ceo.getId();
                curr = "GBP"; sal = (4200L + ((i * 310L) % 4800L)) * 100L;
            } else {
                ceId = ceAu.getId(); brId = brSyd.getId(); dpId = dpSls.getId(); tmId = tmEnt.getId(); mgrId = ceo.getId();
                curr = "AUD"; sal = (7500L + ((i * 420L) % 6000L)) * 100L;
            }

            String status = i > 114 ? "PROBATION" : (i == 42 || i == 77) ? "ON_LEAVE" : (i == 109 ? "NOTICE_PERIOD" : "ACTIVE");
            String first = firsts[(i * 7) % firsts.length];
            String last = lasts[(i * 11) % lasts.length];
            String desig = desigs[i % desigs.length];
            String code = String.format("LPH-%04d", i);
            String email = (first + "." + last + "." + i + "@lankaprime.lk").toLowerCase();
            String acct = "900100200" + String.format("%04d", (2000 + i * 29) % 10000);
            String nic = "19951234" + String.format("%04d", (1000 + i * 19) % 10000);

            createEmployee(UUID.randomUUID(), lanka.getId(), ceId, brId, dpId, tmId, mgrId,
                    code, first, last, email, desig, status, LocalDate.of(2021, 1, 10).plusDays((i * 13L) % 1400L),
                    sal, curr, "Commercial Bank", acct, nic, modes[i % 3]);
        }

        // Tenant 2 employee
        Employee apexEmp = createEmployee(UUID.fromString("22222222-6666-7777-8888-000000000001"), apex.getId(), ceApexLk.getId(), brApexCmb.getId(), dpApexOps.getId(), null, null,
                "APX-0001", "Saman", "Ratnayake", "admin@apexlogistics.lk", "Head of Logistics", "ACTIVE", LocalDate.of(2021, 5, 1),
                78000000L, "LKR", "Sampath Bank", "77112233444512", "198511224512", "ONSITE");

        // Users (password: Nexora@2026!)
        String pwHash = passwordEncoder.encode("Nexora@2026!");
        createUserAndRole(UUID.fromString("11111111-8888-9999-0000-000000000001"), lanka.getId(), ceo.getId(), "admin@lankaprime.lk", ceo.getFullName(), pwHash, rAdmin, null, null);
        createUserAndRole(UUID.fromString("11111111-8888-9999-0000-000000000002"), lanka.getId(), hr.getId(), "hr@lankaprime.lk", hr.getFullName(), pwHash, rHr, null, null);
        createUserAndRole(UUID.fromString("11111111-8888-9999-0000-000000000003"), lanka.getId(), fin.getId(), "finance@lankaprime.lk", fin.getFullName(), pwHash, rFin, null, null);
        createUserAndRole(UUID.fromString("11111111-8888-9999-0000-000000000004"), lanka.getId(), eng.getId(), "eng.lead@lankaprime.lk", eng.getFullName(), pwHash, rDept, null, dpEng.getId());
        createUserAndRole(UUID.fromString("11111111-8888-9999-0000-000000000005"), lanka.getId(), tl.getId(), "team.lead@lankaprime.lk", tl.getFullName(), pwHash, rTl, null, dpEng.getId());
        createUserAndRole(UUID.fromString("11111111-8888-9999-0000-000000000006"), lanka.getId(), std.getId(), "employee@lankaprime.lk", std.getFullName(), pwHash, rEmp, null, null);
        createUserAndRole(UUID.fromString("11111111-8888-9999-0000-000000000007"), lanka.getId(), aud.getId(), "auditor@lankaprime.lk", aud.getFullName(), pwHash, rAud, null, null);
        createUserAndRole(UUID.fromString("22222222-8888-9999-0000-000000000001"), apex.getId(), apexEmp.getId(), "admin@apexlogistics.lk", apexEmp.getFullName(), pwHash, rApexAdmin, null, null);

        // Genesis audit entries
        auditService.recordForTenant(lanka.getId(), null, "system@nexora.hr", "SYSTEM", "TENANT_INITIALIZED", "COMPANY", lanka.getId().toString(),
                "Initialized Lanka Prime Holdings multi-country workforce foundation (120 employees)", null, null, "127.0.0.1", "NexoraSeeder/1.0");
        auditService.recordForTenant(apex.getId(), null, "system@nexora.hr", "SYSTEM", "TENANT_INITIALIZED", "COMPANY", apex.getId().toString(),
                "Initialized Apex Global Logistics isolated tenant", null, null, "127.0.0.1", "NexoraSeeder/1.0");
    }

    private Company createCompany(UUID id, String code, String name, String legal, String plan, String primary, String accent, String curr) {
        Company c = new Company();
        c.setId(id); c.setCode(code); c.setName(name); c.setLegalName(legal);
        c.setPlanTier(plan); c.setPrimaryColor(primary); c.setAccentColor(accent); c.setDefaultCurrency(curr);
        return companyRepo.save(c);
    }

    private CountryEntity createCountry(UUID id, UUID companyId, String code, String name, String reg, String curr, String tz) {
        CountryEntity ce = new CountryEntity();
        ce.setId(id); ce.setCompanyId(companyId); ce.setCountryCode(code); ce.setName(name);
        ce.setRegistrationNumber(reg); ce.setCurrencyCode(curr); ce.setTimezone(tz);
        return countryRepo.save(ce);
    }

    private Branch createBranch(UUID id, UUID companyId, UUID ceId, String code, String name, String city, String addr, String tz, boolean hq) {
        Branch b = new Branch();
        b.setId(id); b.setCompanyId(companyId); b.setCountryEntityId(ceId); b.setCode(code);
        b.setName(name); b.setCity(city); b.setAddress(addr); b.setTimezone(tz); b.setHeadquarters(hq);
        return branchRepo.save(b);
    }

    private Department createDept(UUID id, UUID companyId, UUID branchId, String code, String name, String cc) {
        Department d = new Department();
        d.setId(id); d.setCompanyId(companyId); d.setBranchId(branchId); d.setCode(code); d.setName(name); d.setCostCenter(cc);
        return deptRepo.save(d);
    }

    private Team createTeam(UUID companyId, UUID deptId, String code, String name) {
        Team t = new Team();
        t.setId(UUID.randomUUID()); t.setCompanyId(companyId); t.setDepartmentId(deptId); t.setCode(code); t.setName(name);
        return teamRepo.save(t);
    }

    private Role createRole(UUID companyId, String code, String name, String desc, String scope, boolean sys, Collection<Permission> perms) {
        Role r = new Role();
        r.setId(UUID.randomUUID()); r.setCompanyId(companyId); r.setCode(code); r.setName(name);
        r.setDescription(desc); r.setScopeType(scope); r.setSystemRole(sys);
        r.setPermissions(new HashSet<>(perms));
        return roleRepo.save(r);
    }

    private static List<Permission> pick(Map<String, Permission> map, String... codes) {
        return Arrays.stream(codes).map(map::get).filter(Objects::nonNull).toList();
    }

    private Employee createEmployee(UUID id, UUID companyId, UUID ceId, UUID brId, UUID dpId, UUID tmId, UUID mgrId,
                                    String code, String first, String last, String email, String desig, String status,
                                    LocalDate joinDate, long salMinor, String curr, String bankName, String bankAcct, String nic, String mode) {
        Employee e = new Employee();
        e.setId(id); e.setCompanyId(companyId); e.setCountryEntityId(ceId); e.setBranchId(brId);
        e.setDepartmentId(dpId); e.setTeamId(tmId); e.setManagerId(mgrId);
        e.setEmployeeCode(code); e.setFirstName(first); e.setLastName(last); e.setFullName(first + " " + last);
        e.setWorkEmail(email); e.setPhone("+94 77 100 " + code.substring(4));
        e.setEmergencyContactName("Family Contact (" + last + ")"); e.setEmergencyContactPhone("+94 77 200 " + code.substring(4));
        e.setDesignation(desig); e.setStatus(status); e.setJoinDate(joinDate);
        e.setBaseSalaryMinor(salMinor); e.setSalaryCurrency(curr);
        e.setBankName(bankName); e.setBankBranch("Main Branch");
        e.setBankAccountEncrypted(encryptionService.encrypt(bankAcct));
        e.setBankAccountLast4(FieldEncryptionService.last4(bankAcct));
        e.setNationalIdEncrypted(encryptionService.encrypt(nic));
        e.setNationalIdLast4(FieldEncryptionService.last4(nic));
        e.setWorkLocationMode(mode);
        e.setSkillsJson("[\"Leadership\",\"Domain Expertise\",\"Collaboration\"]");
        e.setQualificationsJson("[\"BSc / Professional Qualification\"]");
        Employee saved = empRepo.save(e);

        EmploymentRecord rec = new EmploymentRecord();
        rec.setId(UUID.randomUUID()); rec.setCompanyId(companyId); rec.setEmployeeId(saved.getId());
        rec.setEventType("HIRED"); rec.setEffectiveDate(joinDate);
        rec.setTitle("Joined as " + desig); rec.setDescription("Initial appointment");
        recordRepo.save(rec);

        if ("PROBATION".equals(status)) {
            OnboardingTask t1 = new OnboardingTask();
            t1.setId(UUID.randomUUID()); t1.setCompanyId(companyId); t1.setEmployeeId(saved.getId());
            t1.setTitle("Verify National ID & Tax Declarations"); t1.setCategory("COMPLIANCE");
            t1.setDueDate(joinDate.plusDays(7)); t1.setCompleted(false);
            onboardingRepo.save(t1);

            OnboardingTask t2 = new OnboardingTask();
            t2.setId(UUID.randomUUID()); t2.setCompanyId(companyId); t2.setEmployeeId(saved.getId());
            t2.setTitle("Provision Laptop, SSO & Security Keys"); t2.setCategory("IT_ACCESS");
            t2.setDueDate(joinDate.plusDays(3)); t2.setCompleted(true);
            onboardingRepo.save(t2);
        }
        return saved;
    }

    private void createUserAndRole(UUID userId, UUID companyId, UUID empId, String email, String fullName, String pwHash, Role role, UUID branchScope, UUID deptScope) {
        UserAccount u = new UserAccount();
        u.setId(userId); u.setCompanyId(companyId); u.setEmployeeId(empId);
        u.setEmail(email); u.setFullName(fullName); u.setPasswordHash(pwHash);
        userRepo.save(u);

        RoleAssignment ra = new RoleAssignment();
        ra.setId(UUID.randomUUID()); ra.setCompanyId(companyId); ra.setUserId(userId);
        ra.setRole(role); ra.setScopeBranchId(branchScope); ra.setScopeDepartmentId(deptScope);
        assignmentRepo.save(ra);
    }
}
