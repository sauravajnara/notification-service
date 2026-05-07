package com.example.notificationservice.kafka;

import com.example.notificationservice.config.KafkaConfig;
import com.example.notificationservice.dto.EmailRequest;
import com.example.notificationservice.service.EmailService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class EmailConsumer {

    private final EmailService emailService;

    @KafkaListener(topics = KafkaConfig.EMAIL_TOPIC, groupId = "${spring.kafka.consumer.group-id}")
    public void consume(EmailRequest request) {
        log.info("Received email event for recipient: {}", request.getTo());
        emailService.sendEmail(request);
    }
}
