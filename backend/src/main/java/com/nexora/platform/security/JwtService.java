package com.nexora.platform.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.*;

@Service
public class JwtService {

    private final SecurityProperties properties;
    private final SecretKey signingKey;

    public JwtService(SecurityProperties properties) {
        this.properties = properties;
        try {
            byte[] decoded = Base64.getDecoder().decode(properties.getJwt().getSecret());
            byte[] keyBytes = decoded.length >= 32
                    ? decoded
                    : MessageDigest.getInstance("SHA-256").digest(properties.getJwt().getSecret().getBytes(StandardCharsets.UTF_8));
            this.signingKey = Keys.hmacShaKeyFor(keyBytes);
        } catch (Exception e) {
            throw new IllegalStateException("Failed to initialize JWT signing key", e);
        }
    }

    public String generateAccessToken(AuthenticatedUser user) {
        Instant now = Instant.now();
        Instant exp = now.plus(properties.getJwt().getAccessTokenMinutes(), ChronoUnit.MINUTES);

        Map<String, Object> claims = new LinkedHashMap<>();
        claims.put("cid", user.companyId().toString());
        if (user.employeeId() != null) {
            claims.put("eid", user.employeeId().toString());
        }
        if (user.sessionId() != null) {
            claims.put("sid", user.sessionId().toString());
        }
        claims.put("email", user.email());
        claims.put("name", user.fullName());
        claims.put("roles", user.roles());
        claims.put("perms", user.permissions());
        claims.put("sbr", user.scopedBranchIds().stream().map(UUID::toString).toList());
        claims.put("sdp", user.scopedDepartmentIds().stream().map(UUID::toString).toList());
        claims.put("scope", user.effectiveScope());

        return Jwts.builder()
                .issuer(properties.getJwt().getIssuer())
                .subject(user.userId().toString())
                .claims(claims)
                .issuedAt(Date.from(now))
                .expiration(Date.from(exp))
                .signWith(signingKey)
                .compact();
    }

    public String generateTemp2FaToken(UUID userId, UUID companyId) {
        Instant now = Instant.now();
        return Jwts.builder()
                .issuer(properties.getJwt().getIssuer())
                .subject(userId.toString())
                .claim("cid", companyId.toString())
                .claim("type", "2fa_pending")
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plus(5, ChronoUnit.MINUTES)))
                .signWith(signingKey)
                .compact();
    }

    public Claims parseToken(String token) {
        return Jwts.parser()
                .verifyWith(signingKey)
                .requireIssuer(properties.getJwt().getIssuer())
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    @SuppressWarnings("unchecked")
    public AuthenticatedUser toAuthenticatedUser(Claims claims) {
        if ("2fa_pending".equals(claims.get("type", String.class))) {
            throw new IllegalArgumentException("2FA verification incomplete");
        }
        UUID userId = UUID.fromString(claims.getSubject());
        UUID companyId = UUID.fromString(claims.get("cid", String.class));
        String eidStr = claims.get("eid", String.class);
        UUID employeeId = eidStr != null ? UUID.fromString(eidStr) : null;
        String sidStr = claims.get("sid", String.class);
        UUID sessionId = sidStr != null ? UUID.fromString(sidStr) : null;

        List<String> roles = claims.get("roles", List.class) != null ? claims.get("roles", List.class) : List.of();
        Collection<String> permsRaw = claims.get("perms", Collection.class);
        Set<String> perms = permsRaw != null ? new HashSet<>(permsRaw) : Set.of();

        Collection<String> sbrRaw = claims.get("sbr", Collection.class);
        Set<UUID> scopedBranches = new HashSet<>();
        if (sbrRaw != null) sbrRaw.forEach(s -> scopedBranches.add(UUID.fromString(s)));

        Collection<String> sdpRaw = claims.get("sdp", Collection.class);
        Set<UUID> scopedDepts = new HashSet<>();
        if (sdpRaw != null) sdpRaw.forEach(s -> scopedDepts.add(UUID.fromString(s)));

        String scope = claims.get("scope", String.class);
        return new AuthenticatedUser(
                userId,
                companyId,
                employeeId,
                sessionId,
                claims.get("email", String.class),
                claims.get("name", String.class),
                roles,
                perms,
                scopedBranches,
                scopedDepts,
                scope != null ? scope : "SELF"
        );
    }
}
