package com.friopar.back.integration;

import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Limit;
import org.springframework.stereotype.Service;

@Service
public class IntegrationLogService {

    private static final Logger log = LoggerFactory.getLogger(IntegrationLogService.class);
    private static final int MAX_MESSAGE_LENGTH = 2000;

    private final IntegrationLogRepository repository;

    public IntegrationLogService(IntegrationLogRepository repository) {
        this.repository = repository;
    }

    /** Never throws — a failure to log must never break the integration it's describing. */
    public void record(IntegrationProvider provider, String action, String orderId, boolean success,
                        Integer statusCode, String message) {
        try {
            String truncated = message != null && message.length() > MAX_MESSAGE_LENGTH
                ? message.substring(0, MAX_MESSAGE_LENGTH) : message;
            repository.save(new IntegrationLog(provider, action, orderId, success, statusCode, truncated));
        } catch (Exception e) {
            log.warn("Não foi possível gravar o log de integração ({} / {})", provider, action, e);
        }
    }

    public List<IntegrationLog> recent(int limit) {
        return repository.findAllByOrderByCreatedAtDesc(Limit.of(limit));
    }
}
