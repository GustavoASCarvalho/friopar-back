package com.friopar.back.integration;

import java.time.Instant;

public record IntegrationLogDto(
    Long id,
    String provider,
    String action,
    String orderId,
    boolean success,
    Integer statusCode,
    String message,
    Instant createdAt
) {
    public static IntegrationLogDto from(IntegrationLog log) {
        return new IntegrationLogDto(
            log.getId(),
            log.getProvider().name(),
            log.getAction(),
            log.getOrderId(),
            log.isSuccess(),
            log.getStatusCode(),
            log.getMessage(),
            log.getCreatedAt()
        );
    }
}
