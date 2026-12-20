package com.nexora.employee.controller;

import com.nexora.employee.entity.OnboardingTask;
import com.nexora.employee.service.EmployeeCsvService;
import com.nexora.employee.service.EmployeeService;
import com.nexora.platform.security.PermissionEvaluatorService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/employees")
@Tag(name = "Employee Management", description = "Employee 360 directory, timeline, onboarding, org chart, and CSV import/export")
public class EmployeeController {

    private final EmployeeService employeeService;
    private final EmployeeCsvService csvService;

    public EmployeeController(EmployeeService employeeService, EmployeeCsvService csvService) {
        this.employeeService = employeeService;
        this.csvService = csvService;
    }

    @GetMapping
    @PreAuthorize("@authz.has('employee.profile.read')")
    @Operation(summary = "Search and filter employees within the caller's authorized scope")
    public Page<EmployeeService.EmployeeSummaryDto> search(
            @RequestParam(required = false) UUID branchId,
            @RequestParam(required = false) UUID departmentId,
            @RequestParam(required = false) UUID countryEntityId,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String query,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        return employeeService.search(
                PermissionEvaluatorService.requireUser(),
                branchId, departmentId, countryEntityId, status, query, page, size
        );
    }

    @GetMapping("/{id}")
    @PreAuthorize("@authz.has('employee.profile.read')")
    @Operation(summary = "Get Employee 360 profile with field-level masking and optional audited sensitive reveal")
    public EmployeeService.EmployeeDetailDto getProfile(
            @PathVariable UUID id,
            @RequestParam(defaultValue = "false") boolean revealSensitive
    ) {
        return employeeService.getProfile(PermissionEvaluatorService.requireUser(), id, revealSensitive);
    }

    @PostMapping
    @PreAuthorize("@authz.has('employee.profile.write')")
    @Operation(summary = "Create a new employee and initialize timeline & onboarding tasks")
    public EmployeeService.EmployeeSummaryDto create(@Valid @RequestBody EmployeeService.CreateEmployeeRequest req) {
        return employeeService.createEmployee(PermissionEvaluatorService.requireUser(), req);
    }

    @PatchMapping("/{id}")
    @PreAuthorize("@authz.has('employee.profile.write')")
    @Operation(summary = "Update employee profile, compensation, or encrypted bank details")
    public EmployeeService.EmployeeDetailDto update(
            @PathVariable UUID id,
            @RequestBody EmployeeService.UpdateEmployeeRequest req
    ) {
        return employeeService.updateEmployee(PermissionEvaluatorService.requireUser(), id, req);
    }

    @PatchMapping("/onboarding-tasks/{taskId}")
    @PreAuthorize("@authz.has('employee.profile.write')")
    @Operation(summary = "Toggle completion state of an onboarding checklist task")
    public OnboardingTask toggleOnboarding(@PathVariable UUID taskId, @RequestBody ToggleTaskRequest req) {
        return employeeService.toggleOnboardingTask(PermissionEvaluatorService.requireUser(), taskId, req.completed());
    }

    @GetMapping("/org-chart")
    @PreAuthorize("@authz.has('org.structure.read')")
    @Operation(summary = "Get flat reporting-line nodes to render interactive org chart")
    public List<EmployeeService.OrgNodeDto> orgChart() {
        return employeeService.getOrgChart(PermissionEvaluatorService.requireUser());
    }

    @PostMapping("/import/preview")
    @PreAuthorize("@authz.has('employee.bulk.import')")
    @Operation(summary = "Validate CSV rows before committing bulk employee import")
    public EmployeeCsvService.CsvPreviewResult previewCsv(@RequestBody CsvPayload payload) {
        return csvService.previewImport(PermissionEvaluatorService.requireUser().companyId(), payload.csvContent());
    }

    @PostMapping("/import/commit")
    @PreAuthorize("@authz.has('employee.bulk.import')")
    @Operation(summary = "Commit valid rows from CSV bulk import")
    public ImportCommitResult commitCsv(@RequestBody CsvPayload payload) {
        int imported = csvService.commitImport(PermissionEvaluatorService.requireUser(), payload.csvContent());
        return new ImportCommitResult(imported);
    }

    @GetMapping(value = "/export", produces = "text/csv")
    @PreAuthorize("@authz.has('employee.bulk.import')")
    @Operation(summary = "Export employee directory to CSV")
    public ResponseEntity<String> exportCsv() {
        String csv = csvService.exportCsv(PermissionEvaluatorService.requireUser());
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=nexora-employees.csv")
                .contentType(MediaType.parseMediaType("text/csv"))
                .body(csv);
    }

    public record ToggleTaskRequest(boolean completed) {}
    public record CsvPayload(String csvContent) {}
    public record ImportCommitResult(int importedCount) {}
}
