package com.nexora.employee.service;

import com.nexora.compliance.service.AuditService;
import com.nexora.employee.entity.Employee;
import com.nexora.employee.entity.EmploymentRecord;
import com.nexora.employee.entity.OnboardingTask;
import com.nexora.employee.repository.EmployeeRepository;
import com.nexora.employee.repository.EmploymentRecordRepository;
import com.nexora.employee.repository.OnboardingTaskRepository;
import com.nexora.platform.exception.ApiException;
import com.nexora.platform.org.entity.Branch;
import com.nexora.platform.org.entity.CountryEntity;
import com.nexora.platform.org.entity.Department;
import com.nexora.platform.org.entity.Team;
import com.nexora.platform.org.repository.BranchRepository;
import com.nexora.platform.org.repository.CountryEntityRepository;
import com.nexora.platform.org.repository.DepartmentRepository;
import com.nexora.platform.org.repository.TeamRepository;
import com.nexora.platform.security.AuthenticatedUser;
import com.nexora.platform.security.FieldEncryptionService;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class EmployeeService {

    private final EmployeeRepository employeeRepo;
    private final EmploymentRecordRepository recordRepo;
    private final OnboardingTaskRepository onboardingRepo;
    private final CountryEntityRepository countryRepo;
    private final BranchRepository branchRepo;
    private final DepartmentRepository deptRepo;
    private final TeamRepository teamRepo;
    private final FieldEncryptionService encryptionService;
    private final AuditService auditService;

    public EmployeeService(EmployeeRepository employeeRepo,
                           EmploymentRecordRepository recordRepo,
                           OnboardingTaskRepository onboardingRepo,
                           CountryEntityRepository countryRepo,
                           BranchRepository branchRepo,
                           DepartmentRepository deptRepo,
                           TeamRepository teamRepo,
                           FieldEncryptionService encryptionService,
                           AuditService auditService) {
        this.employeeRepo = employeeRepo;
        this.recordRepo = recordRepo;
        this.onboardingRepo = onboardingRepo;
        this.countryRepo = countryRepo;
        this.branchRepo = branchRepo;
        this.deptRepo = deptRepo;
        this.teamRepo = teamRepo;
        this.encryptionService = encryptionService;
        this.auditService = auditService;
    }

    @Transactional(readOnly = true)
    public Page<EmployeeSummaryDto> search(AuthenticatedUser actor,
                                           UUID branchId,
                                           UUID departmentId,
                                           UUID countryEntityId,
                                           String status,
                                           String query,
                                           int page,
                                           int size) {
        UUID companyId = actor.companyId();
        List<Employee> all = employeeRepo.findAllByCompanyIdOrderByEmployeeCodeAsc(companyId);

        Map<UUID, Branch> branchMap = branchRepo.findAllByCompanyIdOrderByHeadquartersDescNameAsc(companyId)
                .stream().collect(Collectors.toMap(Branch::getId, Function.identity()));
        Map<UUID, Department> deptMap = deptRepo.findAllByCompanyIdOrderByNameAsc(companyId)
                .stream().collect(Collectors.toMap(Department::getId, Function.identity()));
        Map<UUID, CountryEntity> countryMap = countryRepo.findAllByCompanyIdOrderByNameAsc(companyId)
                .stream().collect(Collectors.toMap(CountryEntity::getId, Function.identity()));

        String q = (query == null || query.isBlank()) ? null : query.trim().toLowerCase();

        List<Employee> filtered = all.stream()
                .filter(e -> isWithinActorScope(actor, e))
                .filter(e -> branchId == null || branchId.equals(e.getBranchId()))
                .filter(e -> departmentId == null || departmentId.equals(e.getDepartmentId()))
                .filter(e -> countryEntityId == null || countryEntityId.equals(e.getCountryEntityId()))
                .filter(e -> status == null || status.isBlank() || status.equalsIgnoreCase(e.getStatus()))
                .filter(e -> q == null
                        || e.getFullName().toLowerCase().contains(q)
                        || e.getEmployeeCode().toLowerCase().contains(q)
                        || e.getWorkEmail().toLowerCase().contains(q)
                        || e.getDesignation().toLowerCase().contains(q))
                .toList();

        int safeSize = Math.min(Math.max(size, 1), 100);
        int safePage = Math.max(page, 0);
        int start = Math.min(safePage * safeSize, filtered.size());
        int end = Math.min(start + safeSize, filtered.size());

        List<EmployeeSummaryDto> content = filtered.subList(start, end).stream()
                .map(e -> toSummary(actor, e, branchMap.get(e.getBranchId()), deptMap.get(e.getDepartmentId()), countryMap.get(e.getCountryEntityId())))
                .toList();

        return new PageImpl<>(content, PageRequest.of(safePage, safeSize, Sort.by("employeeCode")), filtered.size());
    }

    @Transactional
    public EmployeeDetailDto getProfile(AuthenticatedUser actor, UUID employeeId, boolean revealSensitive) {
        UUID companyId = actor.companyId();
        Employee emp = employeeRepo.findByIdAndCompanyId(employeeId, companyId)
                .orElseThrow(() -> ApiException.notFound("Employee", employeeId));

        if (!isWithinActorScope(actor, emp)) {
            throw ApiException.forbidden("Employee is outside your authorized organizational scope");
        }

        boolean isSelf = actor.employeeId() != null && actor.employeeId().equals(emp.getId());
        boolean canViewSalary = actor.hasPermission("employee.salary.read") || isSelf;
        boolean canViewBank = actor.hasPermission("employee.bank.read") || isSelf;

        String bankDisplay = FieldEncryptionService.maskLast4(emp.getBankAccountLast4());
        String nationalIdDisplay = FieldEncryptionService.maskLast4(emp.getNationalIdLast4());

        if (revealSensitive) {
            if (!canViewBank) {
                throw ApiException.forbidden("Missing permission employee.bank.read to reveal sensitive fields");
            }
            if (emp.getBankAccountEncrypted() != null) {
                bankDisplay = encryptionService.decrypt(emp.getBankAccountEncrypted());
            }
            if (emp.getNationalIdEncrypted() != null) {
                nationalIdDisplay = encryptionService.decrypt(emp.getNationalIdEncrypted());
            }
            auditService.record("EMPLOYEE_SENSITIVE_VIEWED", "EMPLOYEE", emp.getId().toString(),
                    "Revealed sensitive bank/national ID details for " + emp.getEmployeeCode(), null, null);
        }

        if (canViewSalary && !isSelf) {
            auditService.record("EMPLOYEE_SALARY_VIEWED", "EMPLOYEE", emp.getId().toString(),
                    "Viewed profile with compensation for " + emp.getEmployeeCode(), null, null);
        }

        Branch branch = branchRepo.findByIdAndCompanyId(emp.getBranchId(), companyId).orElse(null);
        Department dept = deptRepo.findByIdAndCompanyId(emp.getDepartmentId(), companyId).orElse(null);
        CountryEntity country = countryRepo.findByIdAndCompanyId(emp.getCountryEntityId(), companyId).orElse(null);
        Team team = emp.getTeamId() != null ? teamRepo.findByIdAndCompanyId(emp.getTeamId(), companyId).orElse(null) : null;
        Employee manager = emp.getManagerId() != null ? employeeRepo.findByIdAndCompanyId(emp.getManagerId(), companyId).orElse(null) : null;

        List<EmploymentRecord> timeline = recordRepo.findAllByCompanyIdAndEmployeeIdOrderByEffectiveDateDescCreatedAtDesc(companyId, emp.getId());
        List<OnboardingTask> tasks = onboardingRepo.findAllByCompanyIdAndEmployeeIdOrderByDueDateAscCreatedAtAsc(companyId, emp.getId());

        return new EmployeeDetailDto(
                emp.getId(),
                emp.getEmployeeCode(),
                emp.getFirstName(),
                emp.getLastName(),
                emp.getFullName(),
                emp.getWorkEmail(),
                emp.getPersonalEmail(),
                emp.getPhone(),
                emp.getEmergencyContactName(),
                emp.getEmergencyContactPhone(),
                nationalIdDisplay,
                emp.getDesignation(),
                emp.getEmploymentType(),
                emp.getStatus(),
                emp.getJoinDate(),
                emp.getProbationEndDate(),
                emp.getExitDate(),
                canViewSalary ? emp.getBaseSalaryMinor() : null,
                canViewSalary ? emp.getSalaryCurrency() : null,
                !canViewSalary,
                emp.getPayFrequency(),
                canViewBank ? emp.getBankName() : "Masked",
                canViewBank ? emp.getBankBranch() : "Masked",
                bankDisplay,
                !canViewBank || !revealSensitive,
                emp.getWorkLocationMode(),
                emp.getSkillsJson(),
                emp.getQualificationsJson(),
                country != null ? new RefItem(country.getId(), country.getCountryCode(), country.getName()) : null,
                branch != null ? new RefItem(branch.getId(), branch.getCode(), branch.getName()) : null,
                dept != null ? new RefItem(dept.getId(), dept.getCode(), dept.getName()) : null,
                team != null ? new RefItem(team.getId(), team.getCode(), team.getName()) : null,
                manager != null ? new RefItem(manager.getId(), manager.getEmployeeCode(), manager.getFullName()) : null,
                timeline,
                tasks
        );
    }

    @Transactional
    public EmployeeSummaryDto createEmployee(AuthenticatedUser actor, CreateEmployeeRequest req) {
        UUID companyId = actor.companyId();
        String code = req.employeeCode().trim().toUpperCase();
        if (employeeRepo.existsByCompanyIdAndEmployeeCode(companyId, code)) {
            throw ApiException.conflict("EMPLOYEE_CODE_EXISTS", "Employee code already exists: " + code);
        }
        if (employeeRepo.existsByCompanyIdAndWorkEmailIgnoreCase(companyId, req.workEmail().trim())) {
            throw ApiException.conflict("EMPLOYEE_EMAIL_EXISTS", "Work email already exists");
        }

        CountryEntity country = countryRepo.findByIdAndCompanyId(req.countryEntityId(), companyId)
                .orElseThrow(() -> ApiException.notFound("CountryEntity", req.countryEntityId()));
        Branch branch = branchRepo.findByIdAndCompanyId(req.branchId(), companyId)
                .orElseThrow(() -> ApiException.notFound("Branch", req.branchId()));
        Department dept = deptRepo.findByIdAndCompanyId(req.departmentId(), companyId)
                .orElseThrow(() -> ApiException.notFound("Department", req.departmentId()));

        Employee emp = new Employee();
        emp.setId(UUID.randomUUID());
        emp.setCompanyId(companyId);
        emp.setCountryEntityId(country.getId());
        emp.setBranchId(branch.getId());
        emp.setDepartmentId(dept.getId());
        emp.setTeamId(req.teamId());
        emp.setManagerId(req.managerId());
        emp.setEmployeeCode(code);
        emp.setFirstName(req.firstName().trim());
        emp.setLastName(req.lastName().trim());
        emp.setFullName(req.firstName().trim() + " " + req.lastName().trim());
        emp.setWorkEmail(req.workEmail().trim().toLowerCase());
        emp.setPhone(req.phone());
        emp.setDesignation(req.designation().trim());
        emp.setEmploymentType(req.employmentType() != null ? req.employmentType() : "FULL_TIME");
        emp.setStatus(req.status() != null ? req.status() : "PROBATION");
        emp.setJoinDate(req.joinDate() != null ? req.joinDate() : LocalDate.now());
        emp.setBaseSalaryMinor(req.baseSalaryMinor() != null ? req.baseSalaryMinor() : 0L);
        emp.setSalaryCurrency(req.salaryCurrency() != null ? req.salaryCurrency().toUpperCase() : country.getCurrencyCode());
        emp.setWorkLocationMode(req.workLocationMode() != null ? req.workLocationMode() : "HYBRID");
        emp.setBankName(req.bankName());
        emp.setBankBranch(req.bankBranch());

        if (req.bankAccountNumber() != null && !req.bankAccountNumber().isBlank()) {
            emp.setBankAccountEncrypted(encryptionService.encrypt(req.bankAccountNumber().trim()));
            emp.setBankAccountLast4(FieldEncryptionService.last4(req.bankAccountNumber()));
        }
        if (req.nationalId() != null && !req.nationalId().isBlank()) {
            emp.setNationalIdEncrypted(encryptionService.encrypt(req.nationalId().trim()));
            emp.setNationalIdLast4(FieldEncryptionService.last4(req.nationalId()));
        }

        Employee saved = employeeRepo.save(emp);

        EmploymentRecord hired = new EmploymentRecord();
        hired.setId(UUID.randomUUID());
        hired.setCompanyId(companyId);
        hired.setEmployeeId(saved.getId());
        hired.setEventType("HIRED");
        hired.setEffectiveDate(saved.getJoinDate());
        hired.setTitle("Joined as " + saved.getDesignation());
        hired.setDescription("Onboarded to " + dept.getName() + " (" + branch.getName() + ")");
        hired.setCreatedBy(actor.userId());
        recordRepo.save(hired);

        createDefaultOnboardingTasks(companyId, saved.getId(), saved.getJoinDate());

        auditService.record("EMPLOYEE_CREATED", "EMPLOYEE", saved.getId().toString(),
                "Created employee " + saved.getEmployeeCode() + " (" + saved.getFullName() + ")", null, saved.getEmployeeCode());

        return toSummary(actor, saved, branch, dept, country);
    }

    @Transactional
    public EmployeeDetailDto updateEmployee(AuthenticatedUser actor, UUID employeeId, UpdateEmployeeRequest req) {
        UUID companyId = actor.companyId();
        Employee emp = employeeRepo.findByIdAndCompanyId(employeeId, companyId)
                .orElseThrow(() -> ApiException.notFound("Employee", employeeId));

        String beforeSummary = emp.getDesignation() + " | " + emp.getStatus() + " | salary=" + emp.getBaseSalaryMinor();

        if (req.designation() != null && !req.designation().isBlank() && !req.designation().equals(emp.getDesignation())) {
            String prev = emp.getDesignation();
            emp.setDesignation(req.designation().trim());
            addTimeline(companyId, emp.getId(), "PROMOTED", "Role updated to " + emp.getDesignation(), prev, emp.getDesignation(), actor.userId());
        }
        if (req.status() != null && !req.status().isBlank()) emp.setStatus(req.status());
        if (req.phone() != null) emp.setPhone(req.phone());
        if (req.emergencyContactName() != null) emp.setEmergencyContactName(req.emergencyContactName());
        if (req.emergencyContactPhone() != null) emp.setEmergencyContactPhone(req.emergencyContactPhone());
        if (req.workLocationMode() != null) emp.setWorkLocationMode(req.workLocationMode());
        if (req.skillsJson() != null) emp.setSkillsJson(req.skillsJson());

        if (req.baseSalaryMinor() != null && !req.baseSalaryMinor().equals(emp.getBaseSalaryMinor())) {
            long prev = emp.getBaseSalaryMinor();
            emp.setBaseSalaryMinor(req.baseSalaryMinor());
            addTimeline(companyId, emp.getId(), "SALARY_REVISED", "Base compensation updated",
                    emp.getSalaryCurrency() + " " + (prev / 100), emp.getSalaryCurrency() + " " + (req.baseSalaryMinor() / 100), actor.userId());
        }

        if (req.bankAccountNumber() != null && !req.bankAccountNumber().isBlank()) {
            emp.setBankName(req.bankName() != null ? req.bankName() : emp.getBankName());
            emp.setBankBranch(req.bankBranch() != null ? req.bankBranch() : emp.getBankBranch());
            emp.setBankAccountEncrypted(encryptionService.encrypt(req.bankAccountNumber().trim()));
            emp.setBankAccountLast4(FieldEncryptionService.last4(req.bankAccountNumber()));
            auditService.record("EMPLOYEE_BANK_UPDATED", "EMPLOYEE", emp.getId().toString(),
                    "Updated encrypted bank account details for " + emp.getEmployeeCode(), "••••" + emp.getBankAccountLast4(), "UPDATED");
        }

        employeeRepo.save(emp);
        String afterSummary = emp.getDesignation() + " | " + emp.getStatus() + " | salary=" + emp.getBaseSalaryMinor();
        auditService.record("EMPLOYEE_UPDATED", "EMPLOYEE", emp.getId().toString(),
                "Updated profile for " + emp.getEmployeeCode(), beforeSummary, afterSummary);

        return getProfile(actor, employeeId, false);
    }

    @Transactional
    public OnboardingTask toggleOnboardingTask(AuthenticatedUser actor, UUID taskId, boolean completed) {
        OnboardingTask task = onboardingRepo.findByIdAndCompanyId(taskId, actor.companyId())
                .orElseThrow(() -> ApiException.notFound("OnboardingTask", taskId));
        task.setCompleted(completed);
        task.setCompletedAt(completed ? Instant.now() : null);
        task.setCompletedBy(completed ? actor.userId() : null);
        OnboardingTask saved = onboardingRepo.save(task);
        auditService.record("ONBOARDING_TASK_UPDATED", "ONBOARDING_TASK", task.getId().toString(),
                (completed ? "Completed" : "Reopened") + " onboarding task: " + task.getTitle(), null, completed);
        return saved;
    }

    @Transactional(readOnly = true)
    public List<OrgNodeDto> getOrgChart(AuthenticatedUser actor) {
        UUID companyId = actor.companyId();
        List<Employee> employees = employeeRepo.findAllByCompanyIdOrderByEmployeeCodeAsc(companyId);
        Map<UUID, Department> deptMap = deptRepo.findAllByCompanyIdOrderByNameAsc(companyId)
                .stream().collect(Collectors.toMap(Department::getId, Function.identity()));
        Map<UUID, Branch> branchMap = branchRepo.findAllByCompanyIdOrderByHeadquartersDescNameAsc(companyId)
                .stream().collect(Collectors.toMap(Branch::getId, Function.identity()));

        return employees.stream()
                .map(e -> new OrgNodeDto(
                        e.getId(),
                        e.getManagerId(),
                        e.getEmployeeCode(),
                        e.getFullName(),
                        e.getDesignation(),
                        deptMap.get(e.getDepartmentId()) != null ? deptMap.get(e.getDepartmentId()).getName() : "",
                        branchMap.get(e.getBranchId()) != null ? branchMap.get(e.getBranchId()).getName() : "",
                        e.getStatus()
                ))
                .toList();
    }

    private void createDefaultOnboardingTasks(UUID companyId, UUID employeeId, LocalDate joinDate) {
        List<String[]> defaults = List.of(
                new String[]{"Verify National ID & Tax Declarations", "COMPLIANCE", "HR_MANAGER", "3"},
                new String[]{"Sign Digital Employment Contract & PDPA Consent", "LEGAL", "EMPLOYEE", "2"},
                new String[]{"Provision Laptop, SSO & Security Keys", "IT_ACCESS", "COMPANY_ADMIN", "1"},
                new String[]{"Complete 30-Day Role Orientation", "PEOPLE", "TEAM_LEADER", "14"}
        );
        for (String[] def : defaults) {
            OnboardingTask task = new OnboardingTask();
            task.setId(UUID.randomUUID());
            task.setCompanyId(companyId);
            task.setEmployeeId(employeeId);
            task.setTitle(def[0]);
            task.setCategory(def[1]);
            task.setAssignedRole(def[2]);
            task.setDueDate(joinDate.plusDays(Long.parseLong(def[3])));
            task.setCompleted(false);
            onboardingRepo.save(task);
        }
    }

    private void addTimeline(UUID companyId, UUID empId, String type, String title, String prev, String next, UUID actorId) {
        EmploymentRecord rec = new EmploymentRecord();
        rec.setId(UUID.randomUUID());
        rec.setCompanyId(companyId);
        rec.setEmployeeId(empId);
        rec.setEventType(type);
        rec.setEffectiveDate(LocalDate.now());
        rec.setTitle(title);
        rec.setPreviousValue(prev);
        rec.setNewValue(next);
        rec.setCreatedBy(actorId);
        recordRepo.save(rec);
    }

    private boolean isWithinActorScope(AuthenticatedUser actor, Employee e) {
        if (actor.employeeId() != null && actor.employeeId().equals(e.getId())) {
            return true;
        }
        return switch (actor.effectiveScope()) {
            case "PLATFORM", "COMPANY" -> true;
            case "BRANCH" -> actor.scopedBranchIds().isEmpty() || actor.scopedBranchIds().contains(e.getBranchId());
            case "DEPARTMENT" -> actor.scopedDepartmentIds().isEmpty() || actor.scopedDepartmentIds().contains(e.getDepartmentId());
            case "TEAM" -> actor.employeeId() != null && actor.employeeId().equals(e.getManagerId());
            default -> false; // SELF-only users see only themselves
        };
    }

    private EmployeeSummaryDto toSummary(AuthenticatedUser actor, Employee e, Branch b, Department d, CountryEntity c) {
        boolean isSelf = actor.employeeId() != null && actor.employeeId().equals(e.getId());
        boolean canViewSalary = actor.hasPermission("employee.salary.read") || isSelf;
        return new EmployeeSummaryDto(
                e.getId(),
                e.getEmployeeCode(),
                e.getFullName(),
                e.getWorkEmail(),
                e.getDesignation(),
                e.getEmploymentType(),
                e.getStatus(),
                e.getWorkLocationMode(),
                e.getJoinDate(),
                c != null ? c.getCountryCode() : null,
                b != null ? b.getName() : null,
                d != null ? d.getName() : null,
                canViewSalary ? e.getBaseSalaryMinor() : null,
                canViewSalary ? e.getSalaryCurrency() : null
        );
    }

    public record RefItem(UUID id, String code, String name) {}

    public record EmployeeSummaryDto(
            UUID id,
            String employeeCode,
            String fullName,
            String workEmail,
            String designation,
            String employmentType,
            String status,
            String workLocationMode,
            LocalDate joinDate,
            String countryCode,
            String branchName,
            String departmentName,
            Long baseSalaryMinor,
            String salaryCurrency
    ) {}

    public record EmployeeDetailDto(
            UUID id,
            String employeeCode,
            String firstName,
            String lastName,
            String fullName,
            String workEmail,
            String personalEmail,
            String phone,
            String emergencyContactName,
            String emergencyContactPhone,
            String nationalIdDisplay,
            String designation,
            String employmentType,
            String status,
            LocalDate joinDate,
            LocalDate probationEndDate,
            LocalDate exitDate,
            Long baseSalaryMinor,
            String salaryCurrency,
            boolean salaryMasked,
            String payFrequency,
            String bankName,
            String bankBranch,
            String bankAccountDisplay,
            boolean sensitiveMasked,
            String workLocationMode,
            String skillsJson,
            String qualificationsJson,
            RefItem countryEntity,
            RefItem branch,
            RefItem department,
            RefItem team,
            RefItem manager,
            List<EmploymentRecord> timeline,
            List<OnboardingTask> onboardingTasks
    ) {}

    public record OrgNodeDto(
            UUID id,
            UUID managerId,
            String employeeCode,
            String fullName,
            String designation,
            String departmentName,
            String branchName,
            String status
    ) {}

    public record CreateEmployeeRequest(
            @NotNull UUID countryEntityId,
            @NotNull UUID branchId,
            @NotNull UUID departmentId,
            UUID teamId,
            UUID managerId,
            @NotBlank String employeeCode,
            @NotBlank String firstName,
            @NotBlank String lastName,
            @NotBlank @Email String workEmail,
            String phone,
            @NotBlank String designation,
            String employmentType,
            String status,
            LocalDate joinDate,
            Long baseSalaryMinor,
            String salaryCurrency,
            String workLocationMode,
            String bankName,
            String bankBranch,
            String bankAccountNumber,
            String nationalId
    ) {}

    public record UpdateEmployeeRequest(
            String designation,
            String status,
            String phone,
            String emergencyContactName,
            String emergencyContactPhone,
            String workLocationMode,
            String skillsJson,
            Long baseSalaryMinor,
            String bankName,
            String bankBranch,
            String bankAccountNumber
    ) {}
}
