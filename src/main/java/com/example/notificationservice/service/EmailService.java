package com.example.notificationservice.service;

import com.example.notificationservice.dto.EmailRequest;
import com.example.notificationservice.entity.NotificationLog;
import com.example.notificationservice.entity.NotificationStatus;
import com.example.notificationservice.repository.NotificationLogRepository;
import com.example.notificationservice.health.NotificationMetrics;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.retry.annotation.Backoff;
import org.springframework.retry.annotation.Recover;
import org.springframework.retry.annotation.Retryable;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

@Slf4j
@Service
@RequiredArgsConstructor
public class EmailService {

    private final JavaMailSender mailSender;
    private final NotificationLogRepository logRepository;
    private final NotificationMetrics metrics;

    @Retryable(
            retryFor = MailException.class,
            maxAttempts = 3,
            backoff = @Backoff(delay = 2000, multiplier = 2)
    )
    public void sendEmail(EmailRequest request) {
        NotificationLog entry = getOrCreateLog(request);
        entry.setRetryCount(entry.getRetryCount() + 1);
        entry.setLastAttemptAt(LocalDateTime.now());
        entry.setStatus(NotificationStatus.PENDING);
        logRepository.save(entry);
        metrics.incrementRetried();

        SimpleMailMessage message = new SimpleMailMessage();
        message.setTo(request.getTo());
        message.setSubject(request.getSubject());
        message.setText(request.getBody());
        mailSender.send(message);

        entry.setStatus(NotificationStatus.SENT);
        entry.setErrorMessage(null);
        logRepository.save(entry);
        metrics.incrementSent();
        log.info("Email sent successfully to: {}", request.getTo());
    }

    @Recover
    public void recover(MailException ex, EmailRequest request) {
        log.error("All retries exhausted for recipient: {}. Reason: {}", request.getTo(), ex.getMessage());
        metrics.incrementFailed();
        NotificationLog entry = getOrCreateLog(request);
        entry.setStatus(NotificationStatus.FAILED);
        entry.setErrorMessage(ex.getMessage());
        entry.setLastAttemptAt(LocalDateTime.now());
        logRepository.save(entry);
    }

    private NotificationLog getOrCreateLog(EmailRequest request) {
        return logRepository
                .findTopByRecipientAndStatusOrderByCreatedAtDesc(request.getTo(), NotificationStatus.PENDING)
                .orElseGet(() -> {
                    NotificationLog newEntry = new NotificationLog();
                    newEntry.setRecipient(request.getTo());
                    newEntry.setSubject(request.getSubject());
                    newEntry.setBody(request.getBody());
                    return newEntry;
                });
    }
}
