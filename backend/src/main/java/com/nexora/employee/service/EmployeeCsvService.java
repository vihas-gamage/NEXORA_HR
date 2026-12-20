package com.nexora.employee.service;

import com.nexora.compliance.service.AuditService;
import com.nexora.employee.entity.Employee;
import com.nexora.employee.repository.EmployeeRepository;
import com.nexora.platform.org.entity.Branch;
import com.nexora.platform.org.entity.Department;
import com.nexora.platform.org.repository.BranchRepository;
import com.nexora.platform.org.repository.DepartmentRepository;
import com.nexora.platform.security.AuthenticatedUser;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVPrinter;
import org.apache.commons.csv.CSVRecord;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.io.StringReader;
import java.io.StringWriter;
import java.time.LocalDate;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class EmployeeCsvService {

    private final EmployeeRepository employeeRepo;
    private final BranchRepository branchRepo;
    private final DepartmentRepository deptRepo;
    private final EmployeeService employeeService;
    private final AuditService auditService;

    public EmployeeCsvService(EmployeeRepository employeeRepo,
                              BranchRepository branchRepo,
                              DepartmentRepository deptRepo,
                              EmployeeService employeeService,
                              AuditService auditService) {
        this.employeeRepo = employeeRepo;
        this.branchRepo = branchRepo;
        this.deptRepo = deptRepo;
        this.employeeService = employeeService;
        this.auditService = auditService;
    }

    @Transactional(readOnly = true)
    public CsvPreviewResult previewImport(UUID companyId, String csvContent) {
        Map<String, Branch> branchesByCode = branchRepo.findAllByCompanyIdOrderByHeadquartersDescNameAsc(companyId)
                .stream().collect(Collectors.toMap(b -> b.getCode().toUpperCase(), Function.identity()));
        Map<String, Department> deptsByCode = deptRepo.findAllByCompanyIdOrderByNameAsc(companyId)
                .stream().collect(Collectors.toMap(d -> d.getCode().toUpperCase(), Function.identity()));

        List<CsvRowValidation> rows = new ArrayList<>();
        int validCount = 0;

        try (CSVParser parser = CSVFormat.DEFAULT.builder()
                .setHeader()
                .setSkipHeaderRecord(true)
                .setIgnoreHeaderCase(true)
                .setTrim(true)
                .build()
                .parse(new StringReader(csvContent))) {

            for (CSVRecord record : parser) {
                List<String> errors = new ArrayList<>();
                String code = getSafe(record, "employee_code").toUpperCase();
                String firstName = getSafe(record, "first_name");
                String lastName = getSafe(record, "last_name");
                String email = getSafe(record, "work_email");
                String designation = getSafe(record, "designation");
                String branchCode = getSafe(record, "branch_code").toUpperCase();
                String deptCode = getSafe(record, "department_code").toUpperCase();
                String salaryStr = getSafe(record, "base_salary_major");

                if (code.isBlank()) errors.add("Missing employee_code");
                else if (employeeRepo.existsByCompanyIdAndEmployeeCode(companyId, code)) errors.add("Duplicate employee_code: " + code);
                if (firstName.isBlank() || lastName.isBlank()) errors.add("Missing first_name or last_name");
                if (email.isBlank() || !email.contains("@")) errors.add("Invalid work_email");
                else if (employeeRepo.existsByCompanyIdAndWorkEmailIgnoreCase(companyId, email)) errors.add("Duplicate work_email");
                if (designation.isBlank()) errors.add("Missing designation");
                if (!branchesByCode.containsKey(branchCode)) errors.add("Unknown branch_code: " + branchCode);
                if (!deptsByCode.containsKey(deptCode)) errors.add("Unknown department_code: " + deptCode);

                long salaryMinor = 0;
                if (!salaryStr.isBlank()) {
                    try {
                        salaryMinor = Math.round(Double.parseDouble(salaryStr) * 100);
                    } catch (NumberFormatException ex) {
                        errors.add("Invalid numeric base_salary_major");
                    }
                }

                boolean valid = errors.isEmpty();
                if (valid) validCount++;
                rows.add(new CsvRowValidation(record.getRecordNumber(), code, firstName, lastName, email, designation, branchCode, deptCode, salaryMinor, valid, errors));
            }
        } catch (IOException e) {
            throw new IllegalArgumentException("Malformed CSV content: " + e.getMessage());
        }

        return new CsvPreviewResult(rows.size(), validCount, rows.size() - validCount, rows);
    }

    @Transactional
    public int commitImport(AuthenticatedUser actor, String csvContent) {
        UUID companyId = actor.companyId();
        CsvPreviewResult preview = previewImport(companyId, csvContent);

        Map<String, Branch> branchesByCode = branchRepo.findAllByCompanyIdOrderByHeadquartersDescNameAsc(companyId)
                .stream().collect(Collectors.toMap(b -> b.getCode().toUpperCase(), Function.identity()));
        Map<String, Department> deptsByCode = deptRepo.findAllByCompanyIdOrderByNameAsc(companyId)
                .stream().collect(Collectors.toMap(d -> d.getCode().toUpperCase(), Function.identity()));

        int imported = 0;
        for (CsvRowValidation row : preview.rows()) {
            if (!row.valid()) continue;
            Branch branch = branchesByCode.get(row.branchCode());
            Department dept = deptsByCode.get(row.departmentCode());
            employeeService.createEmployee(actor, new EmployeeService.CreateEmployeeRequest(
                    branch.getCountryEntityId(),
                    branch.getId(),
                    dept.getId(),
                    null,
                    null,
                    row.employeeCode(),
                    row.firstName(),
                    row.lastName(),
                    row.workEmail(),
                    null,
                    row.designation(),
                    "FULL_TIME",
                    "PROBATION",
                    LocalDate.now(),
                    row.salaryMinor(),
                    null,
                    "HYBRID",
                    null,
                    null,
                    null,
                    null
            ));
            imported++;
        }

        auditService.record("EMPLOYEE_BULK_IMPORT", "EMPLOYEE", "CSV",
                "Imported " + imported + " employees via CSV bulk import", null, imported);
        return imported;
    }

    @Transactional(readOnly = true)
    public String exportCsv(AuthenticatedUser actor) {
        UUID companyId = actor.companyId();
        List<Employee> employees = employeeRepo.findAllByCompanyIdOrderByEmployeeCodeAsc(companyId);
        Map<UUID, Branch> branchMap = branchRepo.findAllByCompanyIdOrderByHeadquartersDescNameAsc(companyId)
                .stream().collect(Collectors.toMap(Branch::getId, Function.identity()));
        Map<UUID, Department> deptMap = deptRepo.findAllByCompanyIdOrderByNameAsc(companyId)
                .stream().collect(Collectors.toMap(Department::getId, Function.identity()));

        StringWriter writer = new StringWriter();
        try (CSVPrinter printer = new CSVPrinter(writer, CSVFormat.DEFAULT.builder()
                .setHeader("employee_code", "full_name", "work_email", "designation", "branch_code", "department_code", "status", "join_date", "work_location_mode")
                .build())) {
            for (Employee e : employees) {
                printer.printRecord(
                        e.getEmployeeCode(),
                        e.getFullName(),
                        e.getWorkEmail(),
                        e.getDesignation(),
                        branchMap.get(e.getBranchId()) != null ? branchMap.get(e.getBranchId()).getCode() : "",
                        deptMap.get(e.getDepartmentId()) != null ? deptMap.get(e.getDepartmentId()).getCode() : "",
                        e.getStatus(),
                        e.getJoinDate(),
                        e.getWorkLocationMode()
                );
            }
        } catch (IOException ex) {
            throw new IllegalStateException("CSV export failed", ex);
        }

        auditService.record("EMPLOYEE_CSV_EXPORT", "EMPLOYEE", "CSV",
                "Exported " + employees.size() + " employee directory records", null, employees.size());
        return writer.toString();
    }

    private static String getSafe(CSVRecord r, String col) {
        return r.isMapped(col) && r.get(col) != null ? r.get(col).trim() : "";
    }

    public record CsvRowValidation(
            long rowNumber,
            String employeeCode,
            String firstName,
            String lastName,
            String workEmail,
            String designation,
            String branchCode,
            String departmentCode,
            long salaryMinor,
            boolean valid,
            List<String> errors
    ) {}

    public record CsvPreviewResult(int totalRows, int validRows, int invalidRows, List<CsvRowValidation> rows) {}
}
