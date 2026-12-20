package com.nexora.platform.org.repository;

import com.nexora.platform.org.entity.Branch;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface BranchRepository extends JpaRepository<Branch, UUID> {
    List<Branch> findAllByCompanyIdOrderByHeadquartersDescNameAsc(UUID companyId);
    Optional<Branch> findByIdAndCompanyId(UUID id, UUID companyId);
    boolean existsByCompanyIdAndCode(UUID companyId, String code);
}
