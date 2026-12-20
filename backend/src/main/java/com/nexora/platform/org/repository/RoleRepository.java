package com.nexora.platform.org.repository;

import com.nexora.platform.org.entity.Role;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface RoleRepository extends JpaRepository<Role, UUID> {
    List<Role> findAllByCompanyIdOrderBySystemRoleDescNameAsc(UUID companyId);
    Optional<Role> findByIdAndCompanyId(UUID id, UUID companyId);
    Optional<Role> findByCompanyIdAndCode(UUID companyId, String code);
}
