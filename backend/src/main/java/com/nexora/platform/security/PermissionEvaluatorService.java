package com.nexora.platform.security;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import java.util.Optional;

@Component("authz")
public class PermissionEvaluatorService {

    public boolean has(String permissionCode) {
        return currentUser()
                .map(u -> u.hasPermission(permissionCode))
                .orElse(false);
    }

    public boolean hasAny(String... permissionCodes) {
        Optional<AuthenticatedUser> user = currentUser();
        if (user.isEmpty()) return false;
        for (String code : permissionCodes) {
            if (user.get().hasPermission(code)) return true;
        }
        return false;
    }

    public static Optional<AuthenticatedUser> currentUser() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof AuthenticatedUser user) {
            return Optional.of(user);
        }
        return Optional.empty();
    }

    public static AuthenticatedUser requireUser() {
        return currentUser().orElseThrow(() -> new IllegalStateException("No authenticated user in security context"));
    }
}
