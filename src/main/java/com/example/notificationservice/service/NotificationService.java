package com.example.notificationservice.service;

import com.example.notificationservice.dto.EmailRequest;
import com.example.notificationservice.entity.NotificationLog;
import com.example.notificationservice.entity.NotificationStatus;
import com.example.notificationservice.entity.NotificationTemplate;
import com.example.notificationservice.kafka.EmailProducer;
import com.example.notificationservice.repository.NotificationLogRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class NotificationService {

    private final EmailProducer emailProducer;
    private final NotificationLogRepository logRepository;
    private final UserPreferenceService preferenceService;
    private final TemplateService templateService;

    public void publishEmailNotification(EmailRequest request) {
        emailProducer.sendEmailEvent(request);
    }

    /**
     * Sends an email using a named template with optional placeholder variables.
     * Respects user preference — skips if email is disabled for the userId.
     */
    public void publishEmailFromTemplate(String userId, String templateName, Map<String, String> variables) {
        if (!preferenceService.isEmailEnabled(userId)) {
            log.info("Email notifications disabled for userId: {}", userId);
            return;
        }

        NotificationTemplate template = templateService.getByName(templateName);
        String subject = templateService.resolvePlaceholders(template.getSubject(), variables);
        String body = templateService.resolvePlaceholders(template.getBody(), variables);

        EmailRequest request = new EmailRequest();
        request.setTo(userId); // userId is expected to be an email here
        request.setSubject(subject);
        request.setBody(body);

        emailProducer.sendEmailEvent(request);
    }

    public List<NotificationLog> getAllLogs() {
        return logRepository.findAll();
    }

    public List<NotificationLog> getLogsByStatus(NotificationStatus status) {
        return logRepository.findByStatus(status);
    }
}
