package com.algomeet.notificationservice.properties;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;
import lombok.Data;

@Data
@Component
@ConfigurationProperties(prefix = "fcm")
public class FcmProperties {

    /**
     * Absolute path of Firebase service account json
     */
    private String serviceAccountPath;

    /**
     * Firebase project ID (optional but useful)
     */
    private String projectId;
}
