package com.friopar.back.admin.audit;

import java.time.Instant;
import java.util.Map;

public record AuditEntryDto(
    String entityType,
    String entityId,
    String changeType,
    String adminEmail,
    Instant timestamp,
    Map<String, String> before,
    Map<String, String> after
) {}
