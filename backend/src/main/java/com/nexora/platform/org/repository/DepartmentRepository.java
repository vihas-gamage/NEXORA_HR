package com.nexora.platform.org.repository;

import com.nexora.platform.org.entity.Department;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface DepartmentRepository extends JpaRepository<Department, UUID> {
    List<Department> findAllByCompanyIdOrderByNameAsc(UUID companyId);
    Optional<Department> findByIdAndCompanyId(UUID id, UUID companyId);
    boolean existsByCompanyIdAndCode(UUID companyId, String code);
}
