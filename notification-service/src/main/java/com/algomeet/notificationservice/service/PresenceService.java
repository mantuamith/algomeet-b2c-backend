package com.algomeet.notificationservice.service;

import java.time.Duration;

import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
@RequiredArgsConstructor
public class PresenceService {

    private static final String PRESENCE_KEY_PREFIX = "presence:";

    private final StringRedisTemplate redisTemplate;

    private String key(String userKey) {
        return PRESENCE_KEY_PREFIX + userKey;
    }

    public boolean isUserActive(String userKey) {
        Boolean exists = redisTemplate.hasKey(key(userKey));
        log.debug("Presence check user={} active={}", userKey, exists);
        return Boolean.TRUE.equals(exists);
    }

    /** Called by chat-service via event / API (optional) */
    public void markActive(String userKey) {
        redisTemplate.opsForValue()
                .set(key(userKey), "1", Duration.ofMinutes(5));
    }

    public void markInactive(String userKey) {
        redisTemplate.delete(key(userKey));
    }
}