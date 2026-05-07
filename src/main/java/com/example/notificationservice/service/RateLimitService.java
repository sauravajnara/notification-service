package com.example.notificationservice.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;

@Slf4j
@Service
@RequiredArgsConstructor
public class RateLimitService {

    private final RedisTemplate<String, String> redisTemplate;

    @Value("${notification.rate-limit.capacity:10}")
    private long capacity;

    @Value("${notification.rate-limit.refill-duration-minutes:1}")
    private long refillDurationMinutes;

    /**
     * Fixed window counter using Redis INCR + EXPIRE.
     * Each key gets a counter that resets after the window duration.
     * Returns true if request is allowed, false if limit exceeded.
     */
    public boolean isAllowed(String key) {
        String redisKey = "rate_limit:" + key;

        Long count = redisTemplate.opsForValue().increment(redisKey);

        if (count == null) {
            return false;
        }

        // Set expiry only on first request in the window
        if (count == 1) {
            redisTemplate.expire(redisKey, Duration.ofMinutes(refillDurationMinutes));
        }

        if (count > capacity) {
            log.warn("Rate limit exceeded for key: {} (count: {})", key, count);
            return false;
        }

        return true;
    }

    public long getRemainingTokens(String key) {
        String redisKey = "rate_limit:" + key;
        String value = redisTemplate.opsForValue().get(redisKey);
        long current = value != null ? Long.parseLong(value) : 0;
        return Math.max(0, capacity - current);
    }
}
