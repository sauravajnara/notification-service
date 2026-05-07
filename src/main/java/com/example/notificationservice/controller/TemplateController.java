package com.example.notificationservice.controller;

import com.example.notificationservice.dto.TemplateRequest;
import com.example.notificationservice.entity.NotificationTemplate;
import com.example.notificationservice.service.TemplateService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/templates")
@RequiredArgsConstructor
public class TemplateController {

    private final TemplateService templateService;

    @PostMapping
    public ResponseEntity<NotificationTemplate> create(@Valid @RequestBody TemplateRequest request) {
        return ResponseEntity.ok(templateService.create(request));
    }

    @PutMapping("/{id}")
    public ResponseEntity<NotificationTemplate> update(@PathVariable Long id,
                                                       @Valid @RequestBody TemplateRequest request) {
        return ResponseEntity.ok(templateService.update(id, request));
    }

    @GetMapping
    public ResponseEntity<List<NotificationTemplate>> getAll() {
        return ResponseEntity.ok(templateService.getAll());
    }

    @GetMapping("/{id}")
    public ResponseEntity<NotificationTemplate> getById(@PathVariable Long id) {
        return ResponseEntity.ok(templateService.getById(id));
    }

    @GetMapping("/name/{name}")
    public ResponseEntity<NotificationTemplate> getByName(@PathVariable String name) {
        return ResponseEntity.ok(templateService.getByName(name));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        templateService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
