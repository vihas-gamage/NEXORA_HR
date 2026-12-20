package com.nexora.platform.org.repository;

import com.nexora.platform.org.entity.Team;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface TeamRepository extends JpaRepository<Team, UUID> {
    List<Team> findAllByCompanyIdOrderByNameAsc(UUID companyId);
    Optional<Team> findByIdAndCompanyId(UUID id, UUID companyId);
}
