package com.nexora.platform.org.repository;

import com.nexora.platform.org.entity.CountryEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CountryEntityRepository extends JpaRepository<CountryEntity, UUID> {
    List<CountryEntity> findAllByCompanyIdOrderByNameAsc(UUID companyId);
    Optional<CountryEntity> findByIdAndCompanyId(UUID id, UUID companyId);
    boolean existsByCompanyIdAndCountryCode(UUID companyId, String countryCode);
}
