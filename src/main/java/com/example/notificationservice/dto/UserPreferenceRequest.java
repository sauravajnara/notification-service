package com.example.notificationservice.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

import java.util.List;

@Data
public class UserPreferenceRequest {

    @NotBlank
    private String userId;

    private boolean emailEnabled = true;

    private List<String> optedOutCategories;
}
