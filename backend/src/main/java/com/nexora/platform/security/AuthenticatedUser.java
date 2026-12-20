package com.nexora.platform.security;

import java.util.List;
import java.util.Set;
import java.util.UUID;

public record AuthenticatedUser(
        UUID userId,
        UUID companyId,
        UUID employeeId,
        UUID sessionId,
        String email,
        String fullName,
        List<String> roles,
        Set<String> permissions,
        Set<UUID> scopedBranchIds,
        Set<UUID> scopedDepartmentIds,
        String effectiveScope // COMPANY, BRANCH, DEPARTMENT, TEAM, SELF
) {
    public boolean hasPermission(String permissionCode) {
        return permissions.contains(permissionCode);
    }

    public boolean hasRole(String roleCode) {
        return roles.contains(roleCode);
    }
}
