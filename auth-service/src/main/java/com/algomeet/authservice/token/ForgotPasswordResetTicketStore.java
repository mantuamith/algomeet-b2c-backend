package com.algomeet.authservice.token;

import com.algomeet.authservice.config.AuthProperties;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

@Component
@RequiredArgsConstructor
public class ForgotPasswordResetTicketStore {

    private static final String RESET_TICKET_KEY_PREFIX = "FP:TICKET:";

    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;
    private final AuthProperties authProperties;

    public String create(String login) {
        String ticketId = UUID.randomUUID().toString();
        ResetTicketEntry entry = new ResetTicketEntry(
                login.trim().toLowerCase(),
                Instant.now().plusSeconds(authProperties.getOtp().getTtlSeconds())
        );
        redisTemplate.opsForValue().set(key(ticketId), write(entry),
                authProperties.getOtp().getTtlSeconds(), TimeUnit.SECONDS);
        return ticketId;
    }

    public ResetTicketEntry get(String ticketId) {
        String raw = redisTemplate.opsForValue().get(key(ticketId));
        return raw == null ? null : read(raw);
    }

    public void remove(String ticketId) {
        redisTemplate.delete(key(ticketId));
    }

    private String key(String ticketId) {
        return RESET_TICKET_KEY_PREFIX + ticketId;
    }

    private String write(ResetTicketEntry entry) {
        try {
            return objectMapper.writeValueAsString(entry);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Failed to serialize reset ticket", e);
        }
    }

    private ResetTicketEntry read(String raw) {
        try {
            return objectMapper.readValue(raw, ResetTicketEntry.class);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Failed to deserialize reset ticket", e);
        }
    }

    @Data
    @AllArgsConstructor
    @RequiredArgsConstructor
    public static class ResetTicketEntry {
        private String login;
        private Instant expiresAt;
    }
}
