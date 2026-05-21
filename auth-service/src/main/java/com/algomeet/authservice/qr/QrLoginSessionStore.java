package com.algomeet.authservice.qr;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.Optional;

@Component
@RequiredArgsConstructor
public class QrLoginSessionStore {

    private static final String KEY_PREFIX = "QRLOGIN:";

    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;

    public void save(QrLoginSession session, Duration ttl) {
        redisTemplate.opsForValue().set(key(session.getPairingCode()), write(session), ttl);
    }

    public Optional<QrLoginSession> find(String pairingCode) {
        String raw = redisTemplate.opsForValue().get(key(pairingCode));
        if (raw == null || raw.isBlank()) {
            return Optional.empty();
        }
        return Optional.of(read(raw));
    }

    public void delete(String pairingCode) {
        redisTemplate.delete(key(pairingCode));
    }

    private String key(String pairingCode) {
        return KEY_PREFIX + pairingCode;
    }

    private String write(QrLoginSession session) {
        try {
            return objectMapper.writeValueAsString(session);
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException("Failed to serialize QR login session", ex);
        }
    }

    private QrLoginSession read(String raw) {
        try {
            return objectMapper.readValue(raw, QrLoginSession.class);
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException("Failed to deserialize QR login session", ex);
        }
    }
}
