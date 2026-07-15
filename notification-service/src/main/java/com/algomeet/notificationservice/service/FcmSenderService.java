package com.algomeet.notificationservice.service;

import com.google.firebase.FirebaseApp;
import com.google.firebase.messaging.*;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.Map;

@Slf4j
@Service
public class FcmSenderService {

    /**
     * @return the FCM message ID, or null if Firebase isn't configured
     *         (no credentials at startup) so the caller can decide how
     *         to treat "push unavailable" vs. a real send failure.
     */
    public String sendToToken(
            String token,
            String title,
            String body,
            Map<String, String> data
    ) {
        if (FirebaseApp.getApps().isEmpty()) {
            log.warn("Firebase is not initialized; skipping FCM send for token ending in ...{}",
                    safeSuffix(token));
            return null;
        }

        Message message = Message.builder()
                .setToken(token)
                .setNotification(
                        Notification.builder()
                                .setTitle(title)
                                .setBody(body)
                                .build()
                )
                .putAllData(data == null ? Map.of() : data)
                .build();

        try {
            String response = FirebaseMessaging.getInstance().send(message);
            log.info("FCM sent successfully: {}", response);
            return response;
        } catch (FirebaseMessagingException e) {
            log.error("FCM send failed", e);
            throw new RuntimeException("FCM notification failed", e);
        }
    }

    private String safeSuffix(String token) {
        if (token == null || token.length() < 6) {
            return "***";
        }
        return token.substring(token.length() - 6);
    }
}
