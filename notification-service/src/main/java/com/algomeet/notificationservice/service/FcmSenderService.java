package com.algomeet.notificationservice.service;

import com.google.firebase.messaging.*;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.Map;

@Slf4j
@Service
public class FcmSenderService {

    public String sendToToken(
            String token,
            String title,
            String body,
            Map<String, String> data
    ) {

        Message message = Message.builder()
                .setToken(token)
                .setNotification(
                        Notification.builder()
                                .setTitle(title)
                                .setBody(body)
                                .build()
                )
                .putAllData(data)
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
}
