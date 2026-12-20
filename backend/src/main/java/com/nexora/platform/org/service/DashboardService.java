package com.nexora.platform.org.service;

import com.nexora.compliance.entity.AuditLog;
import com.nexora.compliance.repository.AuditLogRepository;
import com.nexora.employee.entity.Employee;
import com.nexora.employee.repository.EmployeeRepository;
import com.nexora.employee.repository.OnboardingTaskRepository;
import com.nexora.platform.org.entity.Branch;
import com.nexora.platform.org.entity.CountryEntity;
import com.nexora.platform.org.entity.Department;
import com.nexora.platform.org.repository.BranchRepository;
import com.nexora.platform.org.repository.CountryEntityRepository;
import com.nexora.platform.org.repository.DepartmentRepository;
import com.nexora.platform.security.AuthenticatedUser;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class DashboardService {

    private final EmployeeRepository employeeRepo;
    private final CountryEntityRepository countryRepo;
    private final BranchRepository branchRepo;
    private final DepartmentRepository deptRepo;
    private final OnboardingTaskRepository onboardingRepo;
    private final AuditLogRepository auditRepo;

    public DashboardService(EmployeeRepository employeeRepo,
                            CountryEntityRepository countryRepo,
                            BranchRepository branchRepo,
                            DepartmentRepository deptRepo,
                            OnboardingTaskRepository onboardingRepo,
                            AuditLogRepository auditRepo) {
        this.employeeRepo = employeeRepo;
        this.countryRepo = countryRepo;
        this.branchRepo = branchRepo;
        this.deptRepo = deptRepo;
        this.onboardingRepo = onboardingRepo;
        this.auditRepo = auditRepo;
    }

    @Transactional(readOnly = true)
    public DashboardSummary getSummary(AuthenticatedUser actor) {
        UUID companyId = actor.companyId();
        List<Employee> employees = employeeRepo.findAllByCompanyIdOrderByEmployeeCodeAsc(companyId);
        List<CountryEntity> countries = countryRepo.findAllByCompanyIdOrderByNameAsc(companyId);
        List<Branch> branches = branchRepo.findAllByCompanyIdOrderByHeadquartersDescNameAsc(companyId);
        List<Department> departments = deptRepo.findAllByCompanyIdOrderByNameAsc(companyId);

        long totalEmployees = employees.size();
        long activeCount = employees.stream().filter(e -> "ACTIVE".equals(e.getStatus())).count();
        long probationCount = employees.stream().filter(e -> "PROBATION".equals(e.getStatus())).count();
        long pendingOnboarding = onboardingRepo.countByCompanyIdAndCompletedFalse(companyId);

        Map<UUID, CountryEntity> countryMap = countries.stream().collect(Collectors.toMap(CountryEntity::getId, Function.identity()));
        Map<UUID, Branch> branchMap = branches.stream().collect(Collectors.toMap(Branch::getId, Function.identity()));
        Map<UUID, Department> deptMap = departments.stream().collect(Collectors.toMap(Department::getId, Function.identity()));

        Map<String, Long> byCountry = new LinkedHashMap<>();
        countries.forEach(c -> byCountry.put(c.getCountryCode(), 0L));
        for (Employee e : employees) {
            CountryEntity c = countryMap.get(e.getCountryEntityId());
            if (c != null) byCountry.merge(c.getCountryCode(), 1L, Long::sum);
        }

        Map<String, Long> byBranch = new LinkedHashMap<>();
        branches.forEach(b -> byBranch.put(b.getName(), 0L));
        for (Employee e : employees) {
            Branch b = branchMap.get(e.getBranchId());
            if (b != null) byBranch.merge(b.getName(), 1L, Long::sum);
        }

        Map<String, Long> byDepartment = new LinkedHashMap<>();
        departments.forEach(d -> byDepartment.put(d.getName(), 0L));
        for (Employee e : employees) {
            Department d = deptMap.get(e.getDepartmentId());
            if (d != null) byDepartment.merge(d.getName(), 1L, Long::sum);
        }

        Map<String, Long> byWorkMode = new LinkedHashMap<>();
        for (Employee e : employees) {
            byWorkMode.merge(e.getWorkLocationMode(), 1L, Long::sum);
        }

        boolean canViewAudit = actor.hasPermission("audit.log.read");
        List<AuditLog> recentAudit = canViewAudit
                ? auditRepo.search(companyId, null, null, null, PageRequest.of(0, 6)).getContent()
                : List.of();

        return new DashboardSummary(
                totalEmployees,
                activeCount,
                probationCount,
                countries.size(),
                branches.size(),
                departments.size(),
                pendingOnboarding,
                byCountry.entrySet().stream().map(e -> new ChartBucket(e.getKey(), e.getValue())).toList(),
                byBranch.entrySet().stream().map(e -> new ChartBucket(e.getKey(), e.getValue())).toList(),
                byDepartment.entrySet().stream().map(e -> new ChartBucket(e.getKey(), e.getValue())).toList(),
                byWorkMode.entrySet().stream().map(e -> new ChartBucket(e.getKey(), e.getValue())).toList(),
                recentAudit
        );
    }

    public record ChartBucket(String label, long value) {}

    public record DashboardSummary(
            long totalEmployees,
            long activeEmployees,
            long probationEmployees,
            long countryCount,
            long branchCount,
            long departmentCount,
            long pendingOnboardingTasks,
            List<ChartBucket> headcountByCountry,
            List<ChartBucket> headcountByBranch,
            List<ChartBucket> headcountByDepartment,
            List<ChartBucket> headcountByWorkMode,
            List<AuditLog> recentAuditEvents
    ) {}
}
