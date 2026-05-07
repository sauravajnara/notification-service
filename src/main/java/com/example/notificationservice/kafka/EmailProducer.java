package com.example.notificationservice.kafka;

import com.example.notificationservice.config.KafkaConfig;
import com.example.notificationservice.dto.EmailRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class EmailProducer {

    private final KafkaTemplate<String, EmailRequest> kafkaTemplate;

    public void sendEmailEvent(EmailRequest request) {
        log.info("Publishing email event to topic [{}] for recipient: {}", KafkaConfig.EMAIL_TOPIC, request.getTo());
        kafkaTemplate.send(KafkaConfig.EMAIL_TOPIC, request.getTo(), request);
    }
}
