package com.nexora.platform.org.repository;

import com.nexora.platform.org.entity.UserAccount;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface UserAccountRepository extends JpaRepository<UserAccount, UUID> {
    Optional<UserAccount> findByEmailIgnoreCase(String email);
    Optional<UserAccount> findByIdAndCompanyId(UUID id, UUID companyId);
    List<UserAccount> findAllByCompanyIdOrderByFullNameAsc(UUID companyId);
}
