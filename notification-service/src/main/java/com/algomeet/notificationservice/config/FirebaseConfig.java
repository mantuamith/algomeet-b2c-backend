package com.algomeet.notificationservice.config;

import com.algomeet.notificationservice.properties.FcmProperties;
import com.google.auth.oauth2.GoogleCredentials;
import com.google.firebase.FirebaseApp;
import com.google.firebase.FirebaseOptions;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Configuration;
import org.springframework.util.StringUtils;

import java.io.FileInputStream;

/**
 * Initializes the Firebase Admin SDK for FCM push delivery.
 *
 * Deliberately fails soft: a missing/invalid service-account credential
 * disables push delivery (FcmSenderService checks FirebaseApp.getApps()
 * before sending) rather than taking down the whole notification-service,
 * which also handles WebSocket delivery, notification persistence, etc.
 */
@Slf4j
@Configuration
@RequiredArgsConstructor
public class FirebaseConfig {

    private final FcmProperties fcmProperties;

    @PostConstruct
    public void init() {
        if (!StringUtils.hasText(fcmProperties.getServiceAccountPath())) {
            log.warn("fcm.service-account-path is not configured; FCM push delivery is disabled.");
            return;
        }

        try (FileInputStream serviceAccount =
                     new FileInputStream(fcmProperties.getServiceAccountPath())) {

            FirebaseOptions options = FirebaseOptions.builder()
                    .setCredentials(GoogleCredentials.fromStream(serviceAccount))
                    .build();

            FirebaseApp.initializeApp(options);
            log.info("Firebase FCM initialized successfully");

        } catch (Exception e) {
            log.warn("Failed to initialize Firebase; FCM push delivery is disabled. reason={}", e.getMessage());
        }
    }
}
