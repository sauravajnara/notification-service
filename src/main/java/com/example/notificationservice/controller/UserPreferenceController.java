package com.example.notificationservice.controller;

import com.example.notificationservice.dto.UserPreferenceRequest;
import com.example.notificationservice.entity.UserPreference;
import com.example.notificationservice.service.UserPreferenceService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/preferences")
@RequiredArgsConstructor
public class UserPreferenceController {

    private final UserPreferenceService preferenceService;

    @PostMapping
    public ResponseEntity<UserPreference> upsert(@Valid @RequestBody UserPreferenceRequest request) {
        return ResponseEntity.ok(preferenceService.upsert(request));
    }

    @GetMapping("/{userId}")
    public ResponseEntity<UserPreference> getByUserId(@PathVariable String userId) {
        return ResponseEntity.ok(preferenceService.getByUserId(userId));
    }

    @GetMapping
    public ResponseEntity<List<UserPreference>> getAll() {
        return ResponseEntity.ok(preferenceService.getAll());
    }

    @DeleteMapping("/{userId}")
    public ResponseEntity<Void> delete(@PathVariable String userId) {
        preferenceService.delete(userId);
        return ResponseEntity.noContent().build();
    }
}
