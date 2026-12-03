package com.friopar.back.notification;

import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Limit;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class AdminNotificationService {

    private static final Logger log = LoggerFactory.getLogger(AdminNotificationService.class);

    private final AdminNotificationRepository repository;

    public AdminNotificationService(AdminNotificationRepository repository) {
        this.repository = repository;
    }

    /** Never throws — a failure to notify must never break the flow that triggered it. */
    public void notify(AdminNotificationType type, String message, String orderId) {
        try {
            repository.save(new AdminNotification(type, message, orderId));
        } catch (Exception e) {
            log.warn("Não foi possível gravar a notificação do admin ({})", type, e);
        }
    }

    public List<AdminNotification> recent(int limit) {
        return repository.findAllByOrderByCreatedAtDesc(Limit.of(limit));
    }

    public void markRead(Long id) {
        AdminNotification notification = repository.findById(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Notificação não encontrada."));
        notification.markRead();
        repository.save(notification);
    }

    public void markAllRead() {
        List<AdminNotification> unread = repository.findAllByReadFalse();
        unread.forEach(AdminNotification::markRead);
        repository.saveAll(unread);
    }
}
