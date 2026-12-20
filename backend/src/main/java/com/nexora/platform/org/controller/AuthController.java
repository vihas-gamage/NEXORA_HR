package com.nexora.platform.org.controller;

import com.nexora.platform.org.entity.UserSession;
import com.nexora.platform.org.service.AuthService;
import com.nexora.platform.security.AuthenticatedUser;
import com.nexora.platform.security.CorrelationAndRateLimitFilter;
import com.nexora.platform.security.PermissionEvaluatorService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/auth")
@Tag(name = "Authentication & Security", description = "JWT login, rotating refresh tokens, TOTP 2FA, and active sessions")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/login")
    @Operation(summary = "Authenticate with email and password")
    public AuthService.LoginResult login(@Valid @RequestBody LoginRequest req, HttpServletRequest http) {
        return authService.login(
                req.email(),
                req.password(),
                req.deviceName(),
                CorrelationAndRateLimitFilter.resolveClientIp(http),
                http.getHeader("User-Agent")
        );
    }

    @PostMapping("/2fa/verify")
    @Operation(summary = "Complete login with 6-digit TOTP verification code")
    public AuthService.LoginResult verify2fa(@Valid @RequestBody Verify2FaRequest req, HttpServletRequest http) {
        return authService.verifyTwoFactor(
                req.tempToken(),
                req.code(),
                req.deviceName(),
                CorrelationAndRateLimitFilter.resolveClientIp(http),
                http.getHeader("User-Agent")
        );
    }

    @PostMapping("/refresh")
    @Operation(summary = "Rotate refresh token and obtain new JWT access token")
    public AuthService.LoginResult refresh(@Valid @RequestBody RefreshRequest req, HttpServletRequest http) {
        return authService.refresh(
                req.refreshToken(),
                CorrelationAndRateLimitFilter.resolveClientIp(http),
                http.getHeader("User-Agent")
        );
    }

    @PostMapping("/logout")
    @Operation(summary = "Sign out and revoke current session refresh tokens")
    public void logout() {
        authService.logout(PermissionEvaluatorService.requireUser());
    }

    @GetMapping("/me")
    @Operation(summary = "Get current authenticated user, roles, permissions, and company branding")
    public AuthService.MeResponse me() {
        return authService.getMe(PermissionEvaluatorService.requireUser());
    }

    @PatchMapping("/preferences")
    @Operation(summary = "Update current user's preferred locale and theme")
    public void updatePreferences(@RequestBody PreferencesRequest req) {
        authService.updatePreferences(PermissionEvaluatorService.requireUser(), req.preferredLocale(), req.themePreference());
    }

    @PostMapping("/2fa/setup")
    @Operation(summary = "Generate a new TOTP secret and otpauth URI")
    public AuthService.TotpEnrollmentResponse setup2fa() {
        return authService.initiateTotpSetup(PermissionEvaluatorService.requireUser());
    }

    @PostMapping("/2fa/enable")
    @Operation(summary = "Verify TOTP code and enable 2FA on account")
    public void enable2fa(@Valid @RequestBody CodeRequest req) {
        authService.enableTotp(PermissionEvaluatorService.requireUser(), req.code());
    }

    @PostMapping("/2fa/disable")
    @Operation(summary = "Disable TOTP 2FA on account")
    public void disable2fa() {
        authService.disableTotp(PermissionEvaluatorService.requireUser());
    }

    @GetMapping("/sessions")
    @Operation(summary = "List active device sessions for the current user")
    public List<UserSession> sessions() {
        return authService.listActiveSessions(PermissionEvaluatorService.requireUser());
    }

    @DeleteMapping("/sessions/{sessionId}")
    @Operation(summary = "Force logout / revoke a specific session")
    public void revokeSession(@PathVariable UUID sessionId) {
        AuthenticatedUser user = PermissionEvaluatorService.requireUser();
        authService.revokeSession(user, sessionId);
    }

    public record LoginRequest(
            @NotBlank @Email String email,
            @NotBlank String password,
            String deviceName
    ) {}

    public record Verify2FaRequest(
            @NotBlank String tempToken,
            @NotBlank @Pattern(regexp = "\\d{6}") String code,
            String deviceName
    ) {}

    public record RefreshRequest(@NotBlank String refreshToken) {}

    public record CodeRequest(@NotBlank @Pattern(regexp = "\\d{6}") String code) {}

    public record PreferencesRequest(String preferredLocale, String themePreference) {}
}
