package com.example.notificationservice.config;

import com.example.notificationservice.service.RateLimitService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

@Slf4j
@Component
@RequiredArgsConstructor
public class RateLimitInterceptor implements HandlerInterceptor {

    private final RateLimitService rateLimitService;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler)
            throws Exception {

        // Use X-User-Id header if present, otherwise fall back to IP
        String key = request.getHeader("X-User-Id");
        if (key == null || key.isBlank()) {
            key = request.getRemoteAddr();
        }

        if (!rateLimitService.isAllowed(key)) {
            log.warn("Rate limit exceeded for key: {}", key);
            response.setStatus(HttpStatus.TOO_MANY_REQUESTS.value());
            response.setContentType("application/json");
            response.getWriter().write("{\"error\": \"Too many requests. Please try again later.\"}");
            return false;
        }

        // Add remaining tokens to response header for client visibility
        response.addHeader("X-Rate-Limit-Remaining",
                String.valueOf(rateLimitService.getRemainingTokens(key)));

        return true;
    }
}
