package com.nexora.platform.tenant;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.hibernate.Session;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.UUID;

/**
 * Enables Hibernate tenantFilter and sets PostgreSQL session-local RLS variable
 * whenever a Spring @Transactional service boundary executes.
 */
@Aspect
@Component
public class TenantFilterAspect {

    @PersistenceContext
    private EntityManager entityManager;

    @Value("${spring.datasource.url:}")
    private String datasourceUrl;

    @Around("@within(org.springframework.transaction.annotation.Transactional) || @annotation(org.springframework.transaction.annotation.Transactional)")
    public Object applyTenantFilter(ProceedingJoinPoint joinPoint) throws Throwable {
        UUID tenantId = TenantContext.getTenantId();
        Session session = entityManager.unwrap(Session.class);
        boolean enabledFilter = false;

        if (tenantId != null) {
            session.enableFilter("tenantFilter").setParameter("companyId", tenantId);
            enabledFilter = true;
            setPostgresSessionSetting("app.current_tenant_id", tenantId.toString());
        } else if (TenantContext.isRlsBypass()) {
            setPostgresSessionSetting("app.rls_bypass", "true");
        }

        try {
            return joinPoint.proceed();
        } finally {
            if (enabledFilter) {
                session.disableFilter("tenantFilter");
            }
        }
    }

    private void setPostgresSessionSetting(String key, String value) {
        if (datasourceUrl != null && datasourceUrl.contains("postgresql")) {
            entityManager.createNativeQuery("SELECT set_config(:k, :v, true)")
                    .setParameter("k", key)
                    .setParameter("v", value)
                    .getSingleResult();
        }
    }
}
