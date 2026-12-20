package com.nexora.platform.security;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.List;

@ConfigurationProperties(prefix = "nexora.security")
public class SecurityProperties {

    private Jwt jwt = new Jwt();
    private Encryption encryption = new Encryption();
    private Lockout lockout = new Lockout();
    private RateLimit rateLimit = new RateLimit();
    private Cors cors = new Cors();

    public static class Jwt {
        private String secret;
        private long accessTokenMinutes = 15;
        private long refreshTokenDays = 14;
        private String issuer = "nexora-hr";

        public String getSecret() { return secret; }
        public void setSecret(String secret) { this.secret = secret; }
        public long getAccessTokenMinutes() { return accessTokenMinutes; }
        public void setAccessTokenMinutes(long accessTokenMinutes) { this.accessTokenMinutes = accessTokenMinutes; }
        public long getRefreshTokenDays() { return refreshTokenDays; }
        public void setRefreshTokenDays(long refreshTokenDays) { this.refreshTokenDays = refreshTokenDays; }
        public String getIssuer() { return issuer; }
        public void setIssuer(String issuer) { this.issuer = issuer; }
    }

    public static class Encryption {
        private String fieldKeyBase64;

        public String getFieldKeyBase64() { return fieldKeyBase64; }
        public void setFieldKeyBase64(String fieldKeyBase64) { this.fieldKeyBase64 = fieldKeyBase64; }
    }

    public static class Lockout {
        private int maxFailedAttempts = 5;
        private int lockMinutes = 15;

        public int getMaxFailedAttempts() { return maxFailedAttempts; }
        public void setMaxFailedAttempts(int maxFailedAttempts) { this.maxFailedAttempts = maxFailedAttempts; }
        public int getLockMinutes() { return lockMinutes; }
        public void setLockMinutes(int lockMinutes) { this.lockMinutes = lockMinutes; }
    }

    public static class RateLimit {
        private int requestsPerMinute = 240;

        public int getRequestsPerMinute() { return requestsPerMinute; }
        public void setRequestsPerMinute(int requestsPerMinute) { this.requestsPerMinute = requestsPerMinute; }
    }

    public static class Cors {
        private List<String> allowedOrigins = List.of("http://localhost:5173");

        public List<String> getAllowedOrigins() { return allowedOrigins; }
        public void setAllowedOrigins(List<String> allowedOrigins) { this.allowedOrigins = allowedOrigins; }
    }

    public Jwt getJwt() { return jwt; }
    public Encryption getEncryption() { return encryption; }
    public Lockout getLockout() { return lockout; }
    public RateLimit getRateLimit() { return rateLimit; }
    public Cors getCors() { return cors; }
}
