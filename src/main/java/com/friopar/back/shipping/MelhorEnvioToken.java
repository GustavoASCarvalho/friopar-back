package com.friopar.back.shipping;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "melhor_envio_tokens")
public class MelhorEnvioToken {

    public static final String SINGLETON_ID = "default";

    @Id
    private String id;

    @Column(name = "access_token")
    private String accessToken;

    @Column(name = "refresh_token")
    private String refreshToken;

    @Column(name = "expires_at")
    private Instant expiresAt;

    @Column(name = "updated_at")
    private Instant updatedAt;

    protected MelhorEnvioToken() {}

    public MelhorEnvioToken(String accessToken, String refreshToken, Instant expiresAt) {
        this.id = SINGLETON_ID;
        apply(accessToken, refreshToken, expiresAt);
    }

    public void apply(String accessToken, String refreshToken, Instant expiresAt) {
        this.accessToken = accessToken;
        this.refreshToken = refreshToken;
        this.expiresAt = expiresAt;
        this.updatedAt = Instant.now();
    }

    public String getId() {
        return id;
    }

    public String getAccessToken() {
        return accessToken;
    }

    public String getRefreshToken() {
        return refreshToken;
    }

    public Instant getExpiresAt() {
        return expiresAt;
    }
}
