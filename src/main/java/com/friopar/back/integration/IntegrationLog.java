package com.friopar.back.integration;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "integration_log")
public class IntegrationLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    private IntegrationProvider provider;

    private String action;

    @Column(name = "order_id")
    private String orderId;

    private boolean success;

    @Column(name = "status_code")
    private Integer statusCode;

    private String message;

    @Column(name = "created_at")
    private Instant createdAt;

    protected IntegrationLog() {}

    public IntegrationLog(IntegrationProvider provider, String action, String orderId, boolean success,
                           Integer statusCode, String message) {
        this.provider = provider;
        this.action = action;
        this.orderId = orderId;
        this.success = success;
        this.statusCode = statusCode;
        this.message = message;
        this.createdAt = Instant.now();
    }

    public Long getId() {
        return id;
    }

    public IntegrationProvider getProvider() {
        return provider;
    }

    public String getAction() {
        return action;
    }

    public String getOrderId() {
        return orderId;
    }

    public boolean isSuccess() {
        return success;
    }

    public Integer getStatusCode() {
        return statusCode;
    }

    public String getMessage() {
        return message;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
