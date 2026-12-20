package com.nexora.platform.org.repository;

import com.nexora.platform.org.entity.Permission;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface PermissionRepository extends JpaRepository<Permission, UUID> {
    List<Permission> findAllByOrderByModuleAscCodeAsc();
    List<Permission> findAllByCodeIn(Iterable<String> codes);
}
