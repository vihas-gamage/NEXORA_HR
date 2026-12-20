package com.nexora.platform.org.repository;

import com.nexora.platform.org.entity.RoleAssignment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface RoleAssignmentRepository extends JpaRepository<RoleAssignment, UUID> {
    List<RoleAssignment> findAllByCompanyIdAndUserId(UUID companyId, UUID userId);
    List<RoleAssignment> findAllByCompanyId(UUID companyId);
    void deleteAllByCompanyIdAndUserId(UUID companyId, UUID userId);
}
