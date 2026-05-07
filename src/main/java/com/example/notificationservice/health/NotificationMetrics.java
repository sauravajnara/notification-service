package com.example.notificationservice.health;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.stereotype.Component;

@Component
public class NotificationMetrics {

    private final Counter emailSentCounter;
    private final Counter emailFailedCounter;
    private final Counter emailRetriedCounter;

    public NotificationMetrics(MeterRegistry registry) {
        this.emailSentCounter = Counter.builder("notification.email.sent")
                .description("Total emails sent successfully")
                .register(registry);

        this.emailFailedCounter = Counter.builder("notification.email.failed")
                .description("Total emails that failed after all retries")
                .register(registry);

        this.emailRetriedCounter = Counter.builder("notification.email.retried")
                .description("Total email retry attempts")
                .register(registry);
    }

    public void incrementSent() {
        emailSentCounter.increment();
    }

    public void incrementFailed() {
        emailFailedCounter.increment();
    }

    public void incrementRetried() {
        emailRetriedCounter.increment();
    }
}
