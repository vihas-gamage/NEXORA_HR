package com.nexora.compliance.controller;

import com.nexora.compliance.entity.AuditLog;
import com.nexora.compliance.service.AuditService;
import com.nexora.platform.security.PermissionEvaluatorService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/audit-logs")
@Tag(name = "Compliance & Audit", description = "Immutable hash-chained audit logs")
public class AuditController {

    private final AuditService auditService;

    public AuditController(AuditService auditService) {
        this.auditService = auditService;
    }

    @GetMapping
    @PreAuthorize("@authz.has('audit.log.read')")
    @Operation(summary = "Search immutable audit logs for the current tenant")
    public Page<AuditLog> list(
            @RequestParam(required = false) String action,
            @RequestParam(required = false) String resourceType,
            @RequestParam(required = false) String query,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "25") int size
    ) {
        UUID companyId = PermissionEvaluatorService.requireUser().companyId();
        return auditService.search(companyId, action, resourceType, query, PageRequest.of(page, Math.min(size, 100)));
    }

    @GetMapping("/verify-chain")
    @PreAuthorize("@authz.has('audit.log.read')")
    @Operation(summary = "Verify tamper-evident SHA-256 hash chain integrity")
    public AuditService.ChainVerificationResult verifyChain() {
        UUID companyId = PermissionEvaluatorService.requireUser().companyId();
        return auditService.verifyChain(companyId);
    }
}
