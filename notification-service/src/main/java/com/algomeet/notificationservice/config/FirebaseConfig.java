package com.algomeet.notificationservice.config;

import com.algomeet.notificationservice.properties.FcmProperties;
import com.google.auth.oauth2.GoogleCredentials;
import com.google.firebase.FirebaseApp;
import com.google.firebase.FirebaseOptions;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Configuration;

import java.io.FileInputStream;

@Slf4j
@Configuration
@RequiredArgsConstructor
public class FirebaseConfig {

    private final FcmProperties fcmProperties;

    @PostConstruct
    public void init() {
        try (FileInputStream serviceAccount =
                     new FileInputStream(fcmProperties.getServiceAccountPath())) {

            FirebaseOptions options = FirebaseOptions.builder()
                    .setCredentials(GoogleCredentials.fromStream(serviceAccount))
                    .build();

            FirebaseApp.initializeApp(options);
            log.info("Firebase FCM initialized successfully");

        } catch (Exception e) {
            log.error("Failed to initialize Firebase", e);
            throw new IllegalStateException("FCM init failed", e);
        }
    }
}
