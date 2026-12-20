package com.nexora.platform.org.service;

import com.nexora.compliance.service.AuditService;
import com.nexora.platform.exception.ApiException;
import com.nexora.platform.org.entity.*;
import com.nexora.platform.org.repository.*;
import com.nexora.platform.security.*;
import com.nexora.platform.tenant.TenantContext;
import io.jsonwebtoken.Claims;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.*;

@Service
public class AuthService {

    private final UserAccountRepository userRepo;
    private final CompanyRepository companyRepo;
    private final RoleAssignmentRepository roleAssignmentRepo;
    private final RefreshTokenRepository refreshTokenRepo;
    private final UserSessionRepository sessionRepo;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final TotpService totpService;
    private final FieldEncryptionService encryptionService;
    private final SecurityProperties securityProperties;
    private final AuditService auditService;
    private final SecureRandom secureRandom = new SecureRandom();

    public AuthService(UserAccountRepository userRepo,
                       CompanyRepository companyRepo,
                       RoleAssignmentRepository roleAssignmentRepo,
                       RefreshTokenRepository refreshTokenRepo,
                       UserSessionRepository sessionRepo,
                       PasswordEncoder passwordEncoder,
                       JwtService jwtService,
                       TotpService totpService,
                       FieldEncryptionService encryptionService,
                       SecurityProperties securityProperties,
                       AuditService auditService) {
        this.userRepo = userRepo;
        this.companyRepo = companyRepo;
        this.roleAssignmentRepo = roleAssignmentRepo;
        this.refreshTokenRepo = refreshTokenRepo;
        this.sessionRepo = sessionRepo;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.totpService = totpService;
        this.encryptionService = encryptionService;
        this.securityProperties = securityProperties;
        this.auditService = auditService;
    }

    @Transactional(noRollbackFor = ApiException.class)
    public LoginResult login(String email, String password, String deviceName, String ipAddress, String userAgent) {
        TenantContext.setRlsBypass(true);
        UserAccount user = userRepo.findByEmailIgnoreCase(email.trim())
                .orElseThrow(() -> ApiException.unauthorized("INVALID_CREDENTIALS", "Invalid email or password"));

        if (!user.isActive()) {
            throw ApiException.forbidden("User account is deactivated");
        }
        if (user.getLockedUntil() != null && user.getLockedUntil().isAfter(Instant.now())) {
            throw ApiException.unauthorized("ACCOUNT_LOCKED", "Account temporarily locked due to repeated failed attempts. Try again later.");
        }

        if (!passwordEncoder.matches(password, user.getPasswordHash())) {
            int attempts = user.getFailedLoginAttempts() + 1;
            user.setFailedLoginAttempts(attempts);
            if (attempts >= securityProperties.getLockout().getMaxFailedAttempts()) {
                user.setLockedUntil(Instant.now().plus(securityProperties.getLockout().getLockMinutes(), ChronoUnit.MINUTES));
            }
            userRepo.save(user);
            auditService.recordForTenant(user.getCompanyId(), user.getId(), user.getEmail(), "ANONYMOUS",
                    "AUTH_LOGIN_FAILED", "USER", user.getId().toString(),
                    "Failed login attempt #" + attempts, null, null, ipAddress, userAgent);
            throw ApiException.unauthorized("INVALID_CREDENTIALS", "Invalid email or password");
        }

        user.setFailedLoginAttempts(0);
        user.setLockedUntil(null);
        userRepo.save(user);

        if (user.isTotpEnabled()) {
            String tempToken = jwtService.generateTemp2FaToken(user.getId(), user.getCompanyId());
            return LoginResult.requiresTwoFactor(tempToken);
        }

        return issueTokensAndSession(user, deviceName, ipAddress, userAgent);
    }

    @Transactional
    public LoginResult verifyTwoFactor(String tempToken, String code, String deviceName, String ipAddress, String userAgent) {
        Claims claims;
        try {
            claims = jwtService.parseToken(tempToken);
        } catch (Exception e) {
            throw ApiException.unauthorized("INVALID_2FA_TOKEN", "2FA session expired or invalid");
        }
        if (!"2fa_pending".equals(claims.get("type", String.class))) {
            throw ApiException.badRequest("INVALID_TOKEN_TYPE", "Expected 2FA challenge token");
        }
        UUID userId = UUID.fromString(claims.getSubject());
        UUID companyId = UUID.fromString(claims.get("cid", String.class));
        TenantContext.setTenantId(companyId);

        UserAccount user = userRepo.findByIdAndCompanyId(userId, companyId)
                .orElseThrow(() -> ApiException.unauthorized("INVALID_2FA_TOKEN", "User not found"));

        String secret = encryptionService.decrypt(user.getTotpSecretEncrypted());
        if (!totpService.verifyCode(secret, code)) {
            throw ApiException.unauthorized("INVALID_2FA_CODE", "Invalid 2FA verification code");
        }

        return issueTokensAndSession(user, deviceName, ipAddress, userAgent);
    }

    @Transactional(noRollbackFor = ApiException.class)
    public LoginResult refresh(String rawRefreshToken, String ipAddress, String userAgent) {
        if (rawRefreshToken == null || rawRefreshToken.isBlank()) {
            throw ApiException.unauthorized("INVALID_REFRESH_TOKEN", "Missing refresh token");
        }
        TenantContext.setRlsBypass(true);
        String hash = sha256Hex(rawRefreshToken);
        RefreshToken existing = refreshTokenRepo.findByTokenHash(hash)
                .orElseThrow(() -> ApiException.unauthorized("INVALID_REFRESH_TOKEN", "Refresh token not recognized"));

        if (existing.getRevokedAt() != null) {
            // Token reuse detected -> revoke entire token family
            List<RefreshToken> familyTokens = refreshTokenRepo.findAllByFamilyIdAndRevokedAtIsNull(existing.getFamilyId());
            Instant now = Instant.now();
            familyTokens.forEach(t -> t.setRevokedAt(now));
            refreshTokenRepo.saveAll(familyTokens);
            throw ApiException.unauthorized("TOKEN_REUSE_DETECTED", "Refresh token already rotated; session family revoked");
        }

        if (existing.getExpiresAt().isBefore(Instant.now())) {
            throw ApiException.unauthorized("REFRESH_TOKEN_EXPIRED", "Refresh token expired");
        }

        existing.setRevokedAt(Instant.now());
        refreshTokenRepo.save(existing);

        UserAccount user = userRepo.findByIdAndCompanyId(existing.getUserId(), existing.getCompanyId())
                .orElseThrow(() -> ApiException.unauthorized("USER_NOT_FOUND", "User no longer exists"));

        UUID sessionId = UUID.randomUUID();
        AuthenticatedUser principal = buildPrincipal(user, sessionId);
        String accessToken = jwtService.generateAccessToken(principal);
        String nextRefresh = createRefreshTokenRecord(user, existing.getFamilyId(), existing.getDeviceInfo(), ipAddress);

        Company company = companyRepo.findById(user.getCompanyId())
                .orElseThrow(() -> ApiException.notFound("Company", user.getCompanyId()));

        return LoginResult.authenticated(accessToken, nextRefresh, principal, company, user.isTotpEnabled(), user.getPreferredLocale(), user.getThemePreference());
    }

    @Transactional
    public void logout(AuthenticatedUser user) {
        if (user.sessionId() != null) {
            sessionRepo.findBySessionIdAndCompanyId(user.sessionId(), user.companyId())
                    .ifPresent(s -> {
                        s.setRevoked(true);
                        sessionRepo.save(s);
                    });
        }
        List<RefreshToken> activeTokens = refreshTokenRepo.findAllByUserIdAndRevokedAtIsNull(user.userId());
        Instant now = Instant.now();
        activeTokens.forEach(t -> t.setRevokedAt(now));
        refreshTokenRepo.saveAll(activeTokens);
        auditService.record("AUTH_LOGOUT", "USER", user.userId().toString(), "User signed out", null, null);
    }

    @Transactional
    public TotpEnrollmentResponse initiateTotpSetup(AuthenticatedUser currentUser) {
        UserAccount user = userRepo.findByIdAndCompanyId(currentUser.userId(), currentUser.companyId())
                .orElseThrow(() -> ApiException.notFound("User", currentUser.userId()));
        String secret = totpService.generateSecret();
        user.setTotpSecretEncrypted(encryptionService.encrypt(secret));
        userRepo.save(user);
        String uri = totpService.buildOtpAuthUri("NEXORA HR", user.getEmail(), secret);
        return new TotpEnrollmentResponse(secret, uri);
    }

    @Transactional
    public void enableTotp(AuthenticatedUser currentUser, String code) {
        UserAccount user = userRepo.findByIdAndCompanyId(currentUser.userId(), currentUser.companyId())
                .orElseThrow(() -> ApiException.notFound("User", currentUser.userId()));
        String secret = encryptionService.decrypt(user.getTotpSecretEncrypted());
        if (secret == null || !totpService.verifyCode(secret, code)) {
            throw ApiException.badRequest("INVALID_2FA_CODE", "Verification code does not match");
        }
        user.setTotpEnabled(true);
        userRepo.save(user);
        auditService.record("SECURITY_2FA_ENABLED", "USER", user.getId().toString(), "Enabled TOTP two-factor authentication", null, null);
    }

    @Transactional
    public void disableTotp(AuthenticatedUser currentUser) {
        UserAccount user = userRepo.findByIdAndCompanyId(currentUser.userId(), currentUser.companyId())
                .orElseThrow(() -> ApiException.notFound("User", currentUser.userId()));
        user.setTotpEnabled(false);
        user.setTotpSecretEncrypted(null);
        userRepo.save(user);
        auditService.record("SECURITY_2FA_DISABLED", "USER", user.getId().toString(), "Disabled TOTP two-factor authentication", null, null);
    }

    @Transactional(readOnly = true)
    public List<UserSession> listActiveSessions(AuthenticatedUser user) {
        return sessionRepo.findAllByCompanyIdAndUserIdAndRevokedFalseOrderByLastSeenAtDesc(user.companyId(), user.userId());
    }

    @Transactional
    public void revokeSession(AuthenticatedUser user, UUID sessionId) {
        UserSession session = sessionRepo.findBySessionIdAndCompanyId(sessionId, user.companyId())
                .orElseThrow(() -> ApiException.notFound("Session", sessionId));
        if (!session.getUserId().equals(user.userId())) {
            throw ApiException.forbidden("Cannot revoke another user's session");
        }
        session.setRevoked(true);
        sessionRepo.save(session);
        auditService.record("SECURITY_SESSION_REVOKED", "SESSION", sessionId.toString(), "Revoked active device session", null, null);
    }

    @Transactional(readOnly = true)
    public MeResponse getMe(AuthenticatedUser principal) {
        UserAccount user = userRepo.findByIdAndCompanyId(principal.userId(), principal.companyId())
                .orElseThrow(() -> ApiException.notFound("User", principal.userId()));
        Company company = companyRepo.findById(principal.companyId())
                .orElseThrow(() -> ApiException.notFound("Company", principal.companyId()));
        return new MeResponse(principal, company, user.isTotpEnabled(), user.getPreferredLocale(), user.getThemePreference());
    }

    @Transactional
    public void updatePreferences(AuthenticatedUser principal, String locale, String theme) {
        UserAccount user = userRepo.findByIdAndCompanyId(principal.userId(), principal.companyId())
                .orElseThrow(() -> ApiException.notFound("User", principal.userId()));
        if (locale != null && !locale.isBlank()) user.setPreferredLocale(locale);
        if (theme != null && !theme.isBlank()) user.setThemePreference(theme);
        userRepo.save(user);
    }

    private LoginResult issueTokensAndSession(UserAccount user, String deviceName, String ipAddress, String userAgent) {
        user.setLastLoginAt(Instant.now());
        userRepo.save(user);

        UUID sessionId = UUID.randomUUID();
        UserSession session = new UserSession();
        session.setId(UUID.randomUUID());
        session.setCompanyId(user.getCompanyId());
        session.setUserId(user.getId());
        session.setSessionId(sessionId);
        session.setDeviceName(deviceName != null && !deviceName.isBlank() ? deviceName : "Web Browser");
        session.setIpAddress(ipAddress);
        session.setUserAgent(userAgent != null && userAgent.length() > 300 ? userAgent.substring(0, 300) : userAgent);
        sessionRepo.save(session);

        AuthenticatedUser principal = buildPrincipal(user, sessionId);
        String accessToken = jwtService.generateAccessToken(principal);
        String rawRefresh = createRefreshTokenRecord(user, UUID.randomUUID(), session.getDeviceName(), ipAddress);

        Company company = companyRepo.findById(user.getCompanyId())
                .orElseThrow(() -> ApiException.notFound("Company", user.getCompanyId()));

        auditService.recordForTenant(user.getCompanyId(), user.getId(), user.getEmail(),
                String.join(",", principal.roles()), "AUTH_LOGIN_SUCCESS", "USER", user.getId().toString(),
                "Authenticated successfully from " + session.getDeviceName(), null, null, ipAddress, userAgent);

        return LoginResult.authenticated(accessToken, rawRefresh, principal, company, user.isTotpEnabled(), user.getPreferredLocale(), user.getThemePreference());
    }

    private AuthenticatedUser buildPrincipal(UserAccount user, UUID sessionId) {
        List<RoleAssignment> assignments = roleAssignmentRepo.findAllByCompanyIdAndUserId(user.getCompanyId(), user.getId());
        List<String> roleCodes = new ArrayList<>();
        Set<String> permissions = new HashSet<>();
        Set<UUID> branchScopes = new HashSet<>();
        Set<UUID> deptScopes = new HashSet<>();
        String effectiveScope = "SELF";

        List<String> scopePrecedence = List.of("SELF", "TEAM", "DEPARTMENT", "BRANCH", "COMPANY", "PLATFORM");

        for (RoleAssignment ra : assignments) {
            Role role = ra.getRole();
            roleCodes.add(role.getCode());
            role.getPermissions().forEach(p -> permissions.add(p.getCode()));
            if (ra.getScopeBranchId() != null) branchScopes.add(ra.getScopeBranchId());
            if (ra.getScopeDepartmentId() != null) deptScopes.add(ra.getScopeDepartmentId());
            if (scopePrecedence.indexOf(role.getScopeType()) > scopePrecedence.indexOf(effectiveScope)) {
                effectiveScope = role.getScopeType();
            }
        }

        return new AuthenticatedUser(
                user.getId(),
                user.getCompanyId(),
                user.getEmployeeId(),
                sessionId,
                user.getEmail(),
                user.getFullName(),
                roleCodes,
                permissions,
                branchScopes,
                deptScopes,
                effectiveScope
        );
    }

    private String createRefreshTokenRecord(UserAccount user, UUID familyId, String deviceInfo, String ipAddress) {
        byte[] bytes = new byte[48];
        secureRandom.nextBytes(bytes);
        String rawToken = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);

        RefreshToken rt = new RefreshToken();
        rt.setId(UUID.randomUUID());
        rt.setCompanyId(user.getCompanyId());
        rt.setUserId(user.getId());
        rt.setTokenHash(sha256Hex(rawToken));
        rt.setFamilyId(familyId);
        rt.setDeviceInfo(deviceInfo);
        rt.setIpAddress(ipAddress);
        rt.setExpiresAt(Instant.now().plus(securityProperties.getJwt().getRefreshTokenDays(), ChronoUnit.DAYS));
        refreshTokenRepo.save(rt);
        return rawToken;
    }

    private static String sha256Hex(String value) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    public record LoginResult(
            boolean twoFactorRequired,
            String tempToken,
            String accessToken,
            String refreshToken,
            AuthenticatedUser user,
            Company company,
            boolean totpEnabled,
            String preferredLocale,
            String themePreference
    ) {
        public static LoginResult requiresTwoFactor(String tempToken) {
            return new LoginResult(true, tempToken, null, null, null, null, true, null, null);
        }

        public static LoginResult authenticated(String accessToken, String refreshToken, AuthenticatedUser user,
                                                Company company, boolean totpEnabled, String locale, String theme) {
            return new LoginResult(false, null, accessToken, refreshToken, user, company, totpEnabled, locale, theme);
        }
    }

    public record TotpEnrollmentResponse(String secret, String otpAuthUri) {}

    public record MeResponse(
            AuthenticatedUser user,
            Company company,
            boolean totpEnabled,
            String preferredLocale,
            String themePreference
    ) {}
}
