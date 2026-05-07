package com.example.notificationservice.controller;

import com.example.notificationservice.dto.EmailRequest;
import com.example.notificationservice.entity.NotificationLog;
import com.example.notificationservice.entity.NotificationStatus;
import com.example.notificationservice.service.NotificationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/notifications")
@RequiredArgsConstructor
public class NotificationController {

    private final NotificationService notificationService;

    @PostMapping("/email")
    public ResponseEntity<String> sendEmail(@Valid @RequestBody EmailRequest request) {
        notificationService.publishEmailNotification(request);
        return ResponseEntity.accepted().body("Email notification queued successfully");
    }

    /**
     * Send email using a saved template.
     * Body: { "userId": "user@example.com", "templateName": "welcome", "variables": { "firstName": "John" } }
     */
    @PostMapping("/email/template")
    public ResponseEntity<String> sendEmailFromTemplate(
            @RequestParam String userId,
            @RequestParam String templateName,
            @RequestBody(required = false) Map<String, String> variables) {
        notificationService.publishEmailFromTemplate(userId, templateName, variables);
        return ResponseEntity.accepted().body("Template-based email queued successfully");
    }

    @GetMapping("/logs")
    public ResponseEntity<List<NotificationLog>> getLogs() {
        return ResponseEntity.ok(notificationService.getAllLogs());
    }

    @GetMapping("/logs/status/{status}")
    public ResponseEntity<List<NotificationLog>> getLogsByStatus(@PathVariable NotificationStatus status) {
        return ResponseEntity.ok(notificationService.getLogsByStatus(status));
    }
}
