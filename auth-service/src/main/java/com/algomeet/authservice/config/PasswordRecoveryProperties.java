package com.algomeet.authservice.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Configuration
@ConfigurationProperties(prefix = "auth.password-recovery")
@Getter
@Setter
public class PasswordRecoveryProperties {
    private long approvalTtlMinutes = 1440;
    private long sessionTtlMinutes = 15;
}
