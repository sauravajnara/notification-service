package com.example.notificationservice.repository;

import com.example.notificationservice.entity.NotificationLog;
import com.example.notificationservice.entity.NotificationStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface NotificationLogRepository extends JpaRepository<NotificationLog, Long> {
    List<NotificationLog> findByStatus(NotificationStatus status);
    List<NotificationLog> findByRecipient(String recipient);
    List<NotificationLog> findByStatusAndRetryCountLessThan(NotificationStatus status, int maxRetries);
    Optional<NotificationLog> findTopByRecipientAndStatusOrderByCreatedAtDesc(String recipient, NotificationStatus status);
}
