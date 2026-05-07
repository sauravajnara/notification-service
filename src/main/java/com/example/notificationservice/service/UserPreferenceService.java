package com.example.notificationservice.service;

import com.example.notificationservice.dto.UserPreferenceRequest;
import com.example.notificationservice.entity.UserPreference;
import com.example.notificationservice.repository.UserPreferenceRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class UserPreferenceService {

    private final UserPreferenceRepository preferenceRepository;

    public UserPreference upsert(UserPreferenceRequest request) {
        UserPreference preference = preferenceRepository.findByUserId(request.getUserId())
                .orElse(new UserPreference());

        preference.setUserId(request.getUserId());
        preference.setEmailEnabled(request.isEmailEnabled());

        String categories = request.getOptedOutCategories() != null
                ? String.join(",", request.getOptedOutCategories())
                : null;
        preference.setOptedOutCategories(categories);

        return preferenceRepository.save(preference);
    }

    public UserPreference getByUserId(String userId) {
        return preferenceRepository.findByUserId(userId)
                .orElseThrow(() -> new RuntimeException("Preference not found for userId: " + userId));
    }

    public List<UserPreference> getAll() {
        return preferenceRepository.findAll();
    }

    public void delete(String userId) {
        UserPreference preference = getByUserId(userId);
        preferenceRepository.delete(preference);
    }

    public boolean isEmailEnabled(String userId) {
        return preferenceRepository.findByUserId(userId)
                .map(UserPreference::isEmailEnabled)
                .orElse(true); // default: enabled if no preference set
    }
}
