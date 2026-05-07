package com.example.notificationservice.service;

import com.example.notificationservice.dto.TemplateRequest;
import com.example.notificationservice.entity.NotificationTemplate;
import com.example.notificationservice.repository.NotificationTemplateRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class TemplateService {

    private final NotificationTemplateRepository templateRepository;

    public NotificationTemplate create(TemplateRequest request) {
        NotificationTemplate template = new NotificationTemplate();
        template.setName(request.getName());
        template.setSubject(request.getSubject());
        template.setBody(request.getBody());
        return templateRepository.save(template);
    }

    public NotificationTemplate update(Long id, TemplateRequest request) {
        NotificationTemplate template = getById(id);
        template.setName(request.getName());
        template.setSubject(request.getSubject());
        template.setBody(request.getBody());
        return templateRepository.save(template);
    }

    public NotificationTemplate getById(Long id) {
        return templateRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Template not found with id: " + id));
    }

    public NotificationTemplate getByName(String name) {
        return templateRepository.findByName(name)
                .orElseThrow(() -> new RuntimeException("Template not found with name: " + name));
    }

    public List<NotificationTemplate> getAll() {
        return templateRepository.findAll();
    }

    public void delete(Long id) {
        templateRepository.deleteById(id);
    }

    /**
     * Resolves placeholders in template body and subject.
     * e.g. "Hello {{firstName}}" with {firstName: "John"} -> "Hello John"
     */
    public String resolvePlaceholders(String text, Map<String, String> variables) {
        if (variables == null || variables.isEmpty()) return text;
        for (Map.Entry<String, String> entry : variables.entrySet()) {
            text = text.replace("{{" + entry.getKey() + "}}", entry.getValue());
        }
        return text;
    }
}
