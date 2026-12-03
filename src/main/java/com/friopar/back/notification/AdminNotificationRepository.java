package com.friopar.back.notification;

import java.util.List;
import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AdminNotificationRepository extends JpaRepository<AdminNotification, Long> {
    List<AdminNotification> findAllByOrderByCreatedAtDesc(Limit limit);

    List<AdminNotification> findAllByReadFalse();

    long countByReadFalse();
}
