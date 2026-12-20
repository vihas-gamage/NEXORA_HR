package com.nexora.compliance.repository;

import com.nexora.compliance.entity.AuditLog;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface AuditLogRepository extends JpaRepository<AuditLog, UUID> {

    Optional<AuditLog> findTopByCompanyIdOrderBySequenceNoDesc(UUID companyId);

    List<AuditLog> findAllByCompanyIdOrderBySequenceNoAsc(UUID companyId);

    @Query("""
            SELECT a FROM AuditLog a
            WHERE a.companyId = :companyId
              AND (:action IS NULL OR a.action = :action)
              AND (:resourceType IS NULL OR a.resourceType = :resourceType)
              AND (:query IS NULL OR LOWER(a.summary) LIKE LOWER(CONCAT('%', :query, '%'))
                   OR LOWER(a.actorEmail) LIKE LOWER(CONCAT('%', :query, '%')))
            ORDER BY a.sequenceNo DESC
            """)
    Page<AuditLog> search(
            @Param("companyId") UUID companyId,
            @Param("action") String action,
            @Param("resourceType") String resourceType,
            @Param("query") String query,
            Pageable pageable
    );
}
