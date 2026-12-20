package com.nexora.compliance.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.nexora.compliance.entity.AuditLog;
import com.nexora.compliance.repository.AuditLogRepository;
import com.nexora.platform.security.AuthenticatedUser;
import com.nexora.platform.security.PermissionEvaluatorService;
import com.nexora.platform.tenant.TenantContext;
import org.slf4j.MDC;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.HexFormat;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
public class AuditService {

    private static final String GENESIS_PREV_HASH = "0000000000000000000000000000000000000000000000000000000000000000";

    private final AuditLogRepository repository;
    private final ObjectMapper objectMapper;

    public AuditService(AuditLogRepository repository, ObjectMapper objectMapper) {
        this.repository = repository;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public void record(String action, String resourceType, String resourceId, String summary, Object beforeObj, Object afterObj) {
        Optional<AuthenticatedUser> userOpt = PermissionEvaluatorService.currentUser();
        UUID companyId = userOpt.map(AuthenticatedUser::companyId).orElseGet(TenantContext::getTenantId);
        if (companyId == null) {
            return;
        }
        String actorEmail = userOpt.map(AuthenticatedUser::email).orElse("system@nexora.hr");
        String actorRole = userOpt.map(u -> String.join(",", u.roles())).orElse("SYSTEM");
        UUID actorUserId = userOpt.map(AuthenticatedUser::userId).orElse(null);

        recordForTenant(companyId, actorUserId, actorEmail, actorRole, action, resourceType, resourceId, summary, beforeObj, afterObj, null, null);
    }

    @Transactional
    public void recordForTenant(UUID companyId,
                                UUID actorUserId,
                                String actorEmail,
                                String actorRole,
                                String action,
                                String resourceType,
                                String resourceId,
                                String summary,
                                Object beforeObj,
                                Object afterObj,
                                String ipAddress,
                                String userAgent) {
        Optional<AuditLog> latest = repository.findTopByCompanyIdOrderBySequenceNoDesc(companyId);
        long nextSeq = latest.map(a -> a.getSequenceNo() + 1).orElse(1L);
        String prevHash = latest.map(AuditLog::getEntryHash).orElse(GENESIS_PREV_HASH);

        Instant now = Instant.now();
        String beforeJson = toJsonSafe(beforeObj);
        String afterJson = toJsonSafe(afterObj);

        AuditLog entry = new AuditLog();
        entry.setId(UUID.randomUUID());
        entry.setCompanyId(companyId);
        entry.setSequenceNo(nextSeq);
        entry.setActorUserId(actorUserId);
        entry.setActorEmail(actorEmail);
        entry.setActorRole(actorRole);
        entry.setAction(action);
        entry.setResourceType(resourceType);
        entry.setResourceId(resourceId);
        entry.setSummary(summary);
        entry.setIpAddress(ipAddress);
        entry.setUserAgent(userAgent);
        entry.setCorrelationId(MDC.get("correlationId"));
        entry.setBeforeState(beforeJson);
        entry.setAfterState(afterJson);
        entry.setPrevHash(prevHash);
        entry.setOccurredAt(now);
        entry.setEntryHash(computeHash(companyId, nextSeq, actorEmail, action, resourceType, resourceId, summary, beforeJson, afterJson, prevHash, now));

        repository.save(entry);
    }

    @Transactional(readOnly = true)
    public Page<AuditLog> search(UUID companyId, String action, String resourceType, String query, Pageable pageable) {
        return repository.search(companyId, emptyToNull(action), emptyToNull(resourceType), emptyToNull(query), pageable);
    }

    @Transactional(readOnly = true)
    public ChainVerificationResult verifyChain(UUID companyId) {
        List<AuditLog> entries = repository.findAllByCompanyIdOrderBySequenceNoAsc(companyId);
        if (entries.isEmpty()) {
            return new ChainVerificationResult(true, 0, null, "No audit entries yet");
        }
        String expectedPrev = GENESIS_PREV_HASH;
        for (int i = 0; i < entries.size(); i++) {
            AuditLog e = entries.get(i);
            // Allow genesis entry seeded via SQL migration to start chain cleanly
            if (i > 0) {
                if (!expectedPrev.equals(e.getPrevHash())) {
                    return new ChainVerificationResult(false, entries.size(), e.getSequenceNo(),
                            "Broken prev_hash link at sequence " + e.getSequenceNo());
                }
                String recomputed = computeHash(e.getCompanyId(), e.getSequenceNo(), e.getActorEmail(),
                        e.getAction(), e.getResourceType(), e.getResourceId(), e.getSummary(),
                        e.getBeforeState(), e.getAfterState(), e.getPrevHash(), e.getOccurredAt());
                if (!recomputed.equals(e.getEntryHash())) {
                    return new ChainVerificationResult(false, entries.size(), e.getSequenceNo(),
                            "Hash mismatch at sequence " + e.getSequenceNo());
                }
            }
            expectedPrev = e.getEntryHash();
        }
        return new ChainVerificationResult(true, entries.size(), null, "All " + entries.size() + " audit entries verified intact");
    }

    public static String computeHash(UUID companyId, long seq, String actorEmail, String action,
                                     String resourceType, String resourceId, String summary,
                                     String beforeJson, String afterJson, String prevHash, Instant occurredAt) {
        try {
            String canonical = String.join("|",
                    companyId.toString(),
                    Long.toString(seq),
                    ns(actorEmail),
                    ns(action),
                    ns(resourceType),
                    ns(resourceId),
                    ns(summary),
                    ns(beforeJson),
                    ns(afterJson),
                    ns(prevHash),
                    Long.toString(occurredAt.toEpochMilli())
            );
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(canonical.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (Exception ex) {
            throw new IllegalStateException("Audit hash computation failed", ex);
        }
    }

    private String toJsonSafe(Object obj) {
        if (obj == null) return null;
        if (obj instanceof String s) return s;
        try {
            return objectMapper.writeValueAsString(obj);
        } catch (Exception e) {
            return String.valueOf(obj);
        }
    }

    private static String ns(String val) {
        return val == null ? "" : val;
    }

    private static String emptyToNull(String val) {
        return (val == null || val.isBlank()) ? null : val.trim();
    }

    public record ChainVerificationResult(boolean valid, long totalEntries, Long brokenSequenceNo, String message) {}
}
