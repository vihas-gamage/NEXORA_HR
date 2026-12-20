package com.nexora.platform.org.repository;

import com.nexora.platform.org.entity.UserSession;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface UserSessionRepository extends JpaRepository<UserSession, UUID> {
    List<UserSession> findAllByCompanyIdAndUserIdAndRevokedFalseOrderByLastSeenAtDesc(UUID companyId, UUID userId);
    Optional<UserSession> findBySessionIdAndCompanyId(UUID sessionId, UUID companyId);
}
