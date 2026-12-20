package com.nexora.platform.org.service;

import com.nexora.compliance.service.AuditService;
import com.nexora.platform.exception.ApiException;
import com.nexora.platform.org.entity.Permission;
import com.nexora.platform.org.entity.Role;
import com.nexora.platform.org.entity.RoleAssignment;
import com.nexora.platform.org.entity.UserAccount;
import com.nexora.platform.org.repository.PermissionRepository;
import com.nexora.platform.org.repository.RoleAssignmentRepository;
import com.nexora.platform.org.repository.RoleRepository;
import com.nexora.platform.org.repository.UserAccountRepository;
import com.nexora.platform.security.AuthenticatedUser;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

@Service
public class RbacService {

    private final PermissionRepository permissionRepo;
    private final RoleRepository roleRepo;
    private final RoleAssignmentRepository assignmentRepo;
    private final UserAccountRepository userRepo;
    private final AuditService auditService;

    public RbacService(PermissionRepository permissionRepo,
                       RoleRepository roleRepo,
                       RoleAssignmentRepository assignmentRepo,
                       UserAccountRepository userRepo,
                       AuditService auditService) {
        this.permissionRepo = permissionRepo;
        this.roleRepo = roleRepo;
        this.assignmentRepo = assignmentRepo;
        this.userRepo = userRepo;
        this.auditService = auditService;
    }

    @Transactional(readOnly = true)
    public RbacMatrixResponse getMatrix(UUID companyId) {
        List<Permission> permissions = permissionRepo.findAllByOrderByModuleAscCodeAsc();
        List<Role> roles = roleRepo.findAllByCompanyIdOrderBySystemRoleDescNameAsc(companyId);
        List<UserAccount> users = userRepo.findAllByCompanyIdOrderByFullNameAsc(companyId);
        List<RoleAssignment> assignments = assignmentRepo.findAllByCompanyId(companyId);

        Map<UUID, List<RoleAssignmentSummary>> byUser = new HashMap<>();
        for (RoleAssignment ra : assignments) {
            byUser.computeIfAbsent(ra.getUserId(), k -> new ArrayList<>())
                    .add(new RoleAssignmentSummary(ra.getId(), ra.getRole().getId(), ra.getRole().getCode(), ra.getRole().getName(), ra.getScopeBranchId(), ra.getScopeDepartmentId()));
        }

        List<UserRoleSummary> userSummaries = users.stream()
                .map(u -> new UserRoleSummary(u.getId(), u.getEmail(), u.getFullName(), u.isTotpEnabled(),
                        byUser.getOrDefault(u.getId(), List.of())))
                .toList();

        return new RbacMatrixResponse(permissions, roles, userSummaries);
    }

    @Transactional
    public Role createCustomRole(AuthenticatedUser actor, CreateRoleRequest req) {
        UUID companyId = actor.companyId();
        String code = req.code().trim().toUpperCase().replace(' ', '_');
        if (roleRepo.findByCompanyIdAndCode(companyId, code).isPresent()) {
            throw ApiException.conflict("ROLE_EXISTS", "Role code already exists: " + code);
        }
        Role role = new Role();
        role.setId(UUID.randomUUID());
        role.setCompanyId(companyId);
        role.setCode(code);
        role.setName(req.name().trim());
        role.setDescription(req.description());
        role.setScopeType(req.scopeType() != null ? req.scopeType() : "COMPANY");
        role.setSystemRole(false);
        role.setPermissions(new HashSet<>(permissionRepo.findAllByCodeIn(req.permissionCodes())));
        Role saved = roleRepo.save(role);
        auditService.record("RBAC_ROLE_CREATED", "ROLE", saved.getId().toString(),
                "Created custom role " + saved.getName() + " (" + saved.getCode() + ")", null, req.permissionCodes());
        return saved;
    }

    @Transactional
    public Role updateRolePermissions(AuthenticatedUser actor, UUID roleId, List<String> permissionCodes) {
        Role role = roleRepo.findByIdAndCompanyId(roleId, actor.companyId())
                .orElseThrow(() -> ApiException.notFound("Role", roleId));
        if ("COMPANY_ADMIN".equals(role.getCode()) || "SUPER_ADMIN".equals(role.getCode())) {
            throw ApiException.badRequest("SYSTEM_ROLE_LOCKED", "Admin system roles must retain full permissions");
        }
        List<String> before = role.getPermissions().stream().map(Permission::getCode).sorted().toList();
        role.setPermissions(new HashSet<>(permissionRepo.findAllByCodeIn(permissionCodes)));
        Role saved = roleRepo.save(role);
        auditService.record("RBAC_ROLE_UPDATED", "ROLE", saved.getId().toString(),
                "Updated permissions for role " + saved.getName(), before, permissionCodes);
        return saved;
    }

    @Transactional
    public void assignRoleToUser(AuthenticatedUser actor, AssignRoleRequest req) {
        UUID companyId = actor.companyId();
        UserAccount user = userRepo.findByIdAndCompanyId(req.userId(), companyId)
                .orElseThrow(() -> ApiException.notFound("User", req.userId()));
        Role role = roleRepo.findByIdAndCompanyId(req.roleId(), companyId)
                .orElseThrow(() -> ApiException.notFound("Role", req.roleId()));

        if (req.replaceExisting()) {
            assignmentRepo.deleteAllByCompanyIdAndUserId(companyId, user.getId());
        }
        RoleAssignment ra = new RoleAssignment();
        ra.setId(UUID.randomUUID());
        ra.setCompanyId(companyId);
        ra.setUserId(user.getId());
        ra.setRole(role);
        ra.setScopeBranchId(req.scopeBranchId());
        ra.setScopeDepartmentId(req.scopeDepartmentId());
        ra.setAssignedBy(actor.userId());
        assignmentRepo.save(ra);

        auditService.record("RBAC_ROLE_ASSIGNED", "USER", user.getId().toString(),
                "Assigned role " + role.getCode() + " to " + user.getEmail(), null, role.getCode());
    }

    public record RbacMatrixResponse(List<Permission> permissions, List<Role> roles, List<UserRoleSummary> users) {}
    public record RoleAssignmentSummary(UUID assignmentId, UUID roleId, String roleCode, String roleName, UUID scopeBranchId, UUID scopeDepartmentId) {}
    public record UserRoleSummary(UUID userId, String email, String fullName, boolean totpEnabled, List<RoleAssignmentSummary> assignments) {}
    public record CreateRoleRequest(String code, String name, String description, String scopeType, List<String> permissionCodes) {}
    public record AssignRoleRequest(UUID userId, UUID roleId, UUID scopeBranchId, UUID scopeDepartmentId, boolean replaceExisting) {}
}
