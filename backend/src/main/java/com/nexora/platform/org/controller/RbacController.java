package com.nexora.platform.org.controller;

import com.nexora.platform.org.entity.Role;
import com.nexora.platform.org.service.RbacService;
import com.nexora.platform.security.PermissionEvaluatorService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/rbac")
@Tag(name = "Roles & Permissions", description = "Granular RBAC + ABAC permission matrix and role assignments")
public class RbacController {

    private final RbacService rbacService;

    public RbacController(RbacService rbacService) {
        this.rbacService = rbacService;
    }

    @GetMapping("/matrix")
    @PreAuthorize("@authz.has('rbac.role.read')")
    @Operation(summary = "Get permissions catalog, roles, and user role assignments")
    public RbacService.RbacMatrixResponse matrix() {
        return rbacService.getMatrix(PermissionEvaluatorService.requireUser().companyId());
    }

    @PostMapping("/roles")
    @PreAuthorize("@authz.has('rbac.role.manage')")
    @Operation(summary = "Create a custom role with granular permissions")
    public Role createRole(@Valid @RequestBody RbacService.CreateRoleRequest req) {
        return rbacService.createCustomRole(PermissionEvaluatorService.requireUser(), req);
    }

    @PutMapping("/roles/{roleId}/permissions")
    @PreAuthorize("@authz.has('rbac.role.manage')")
    @Operation(summary = "Update permissions assigned to a role")
    public Role updatePermissions(@PathVariable UUID roleId, @RequestBody UpdatePermissionsRequest req) {
        return rbacService.updateRolePermissions(PermissionEvaluatorService.requireUser(), roleId, req.permissionCodes());
    }

    @PostMapping("/assignments")
    @PreAuthorize("@authz.has('rbac.role.manage')")
    @Operation(summary = "Assign a role (and optional branch/department scope) to a user")
    public void assignRole(@Valid @RequestBody RbacService.AssignRoleRequest req) {
        rbacService.assignRoleToUser(PermissionEvaluatorService.requireUser(), req);
    }

    public record UpdatePermissionsRequest(List<String> permissionCodes) {}
}
