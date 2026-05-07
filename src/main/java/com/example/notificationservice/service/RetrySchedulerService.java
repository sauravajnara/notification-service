package com.example.notificationservice.service;

import com.example.notificationservice.dto.EmailRequest;
import com.example.notificationservice.entity.NotificationLog;
import com.example.notificationservice.entity.NotificationStatus;
import com.example.notificationservice.repository.NotificationLogRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class RetrySchedulerService {

    private static final int MAX_RETRIES = 5;

    private final NotificationLogRepository logRepository;
    private final EmailService emailService;

    /**
     * Runs every 5 minutes.
     * Picks up FAILED records that haven't exceeded MAX_RETRIES and retries them.
     */
    @Scheduled(fixedDelayString = "${notification.retry.interval-ms:300000}")
    public void retryFailedNotifications() {
        List<NotificationLog> failedLogs = logRepository
                .findByStatusAndRetryCountLessThan(NotificationStatus.FAILED, MAX_RETRIES);

        if (failedLogs.isEmpty()) {
            log.debug("No failed notifications to retry.");
            return;
        }

        log.info("Retrying {} failed notification(s)...", failedLogs.size());

        for (NotificationLog failedLog : failedLogs) {
            EmailRequest request = new EmailRequest();
            request.setTo(failedLog.getRecipient());
            request.setSubject(failedLog.getSubject());
            request.setBody(failedLog.getBody());

            log.info("Retrying email to: {} (attempt #{})", failedLog.getRecipient(), failedLog.getRetryCount() + 1);
            emailService.sendEmail(request);
        }
    }
}
