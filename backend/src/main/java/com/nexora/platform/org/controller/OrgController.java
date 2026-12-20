package com.nexora.platform.org.controller;

import com.nexora.platform.org.entity.*;
import com.nexora.platform.org.service.OrgStructureService;
import com.nexora.platform.security.PermissionEvaluatorService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/org")
@Tag(name = "Organization Structure", description = "Country entities, branches, departments, teams, and company branding")
public class OrgController {

    private final OrgStructureService orgService;

    public OrgController(OrgStructureService orgService) {
        this.orgService = orgService;
    }

    @GetMapping("/overview")
    @PreAuthorize("@authz.has('org.structure.read')")
    @Operation(summary = "Get full organization hierarchy for the current tenant")
    public OrgStructureService.OrgOverviewResponse overview() {
        return orgService.getOverview(PermissionEvaluatorService.requireUser().companyId());
    }

    @PostMapping("/countries")
    @PreAuthorize("@authz.has('org.structure.write')")
    @Operation(summary = "Add a new country legal entity")
    public CountryEntity createCountry(@Valid @RequestBody OrgStructureService.CreateCountryRequest req) {
        return orgService.createCountryEntity(PermissionEvaluatorService.requireUser(), req);
    }

    @PostMapping("/branches")
    @PreAuthorize("@authz.has('org.structure.write')")
    @Operation(summary = "Create a new office branch")
    public Branch createBranch(@Valid @RequestBody OrgStructureService.CreateBranchRequest req) {
        return orgService.createBranch(PermissionEvaluatorService.requireUser(), req);
    }

    @PostMapping("/departments")
    @PreAuthorize("@authz.has('org.structure.write')")
    @Operation(summary = "Create a new department")
    public Department createDepartment(@Valid @RequestBody OrgStructureService.CreateDepartmentRequest req) {
        return orgService.createDepartment(PermissionEvaluatorService.requireUser(), req);
    }

    @PostMapping("/teams")
    @PreAuthorize("@authz.has('org.structure.write')")
    @Operation(summary = "Create a new team within a department")
    public Team createTeam(@Valid @RequestBody OrgStructureService.CreateTeamRequest req) {
        return orgService.createTeam(PermissionEvaluatorService.requireUser(), req);
    }

    @PatchMapping("/company-settings")
    @PreAuthorize("@authz.has('company.settings.write')")
    @Operation(summary = "Update white-label branding and default locale/currency")
    public Company updateCompanySettings(@RequestBody OrgStructureService.UpdateCompanySettingsRequest req) {
        return orgService.updateCompanySettings(PermissionEvaluatorService.requireUser(), req);
    }
}
