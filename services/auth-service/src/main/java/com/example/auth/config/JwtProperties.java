package com.example.auth.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Component
@ConfigurationProperties(prefix = "app.jwt")
public class JwtProperties {
    private String secret = "default-secret-change-in-production-use-secrets-manager";
    private long accessTokenValiditySeconds = 900;   // 15 min
    private long refreshTokenValiditySeconds = 86400 * 7; // 7 days

    public String getSecret() { return secret; }
    public void setSecret(String secret) { this.secret = secret; }
    public long getAccessTokenValiditySeconds() { return accessTokenValiditySeconds; }
    public void setAccessTokenValiditySeconds(long accessTokenValiditySeconds) { this.accessTokenValiditySeconds = accessTokenValiditySeconds; }
    public long getRefreshTokenValiditySeconds() { return refreshTokenValiditySeconds; }
    public void setRefreshTokenValiditySeconds(long refreshTokenValiditySeconds) { this.refreshTokenValiditySeconds = refreshTokenValiditySeconds; }
}
