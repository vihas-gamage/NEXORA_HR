package com.nexora.platform.tenant;

import org.slf4j.MDC;

import java.util.UUID;

public final class TenantContext {
    private static final ThreadLocal<UUID> CURRENT_TENANT = new ThreadLocal<>();
    private static final ThreadLocal<Boolean> RLS_BYPASS = ThreadLocal.withInitial(() -> Boolean.FALSE);

    private TenantContext() {}

    public static void setTenantId(UUID tenantId) {
        if (tenantId == null) {
            clear();
            return;
        }
        CURRENT_TENANT.set(tenantId);
        MDC.put("tenantId", tenantId.toString());
    }

    public static UUID getTenantId() {
        return CURRENT_TENANT.get();
    }

    public static void setRlsBypass(boolean bypass) {
        RLS_BYPASS.set(bypass);
    }

    public static boolean isRlsBypass() {
        return Boolean.TRUE.equals(RLS_BYPASS.get());
    }

    public static void clear() {
        CURRENT_TENANT.remove();
        RLS_BYPASS.remove();
        MDC.remove("tenantId");
    }
}
