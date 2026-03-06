package com.algomeet.userservice.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Configuration
@ConfigurationProperties(prefix = "algomeet.onboarding")
@Getter
@Setter
public class OnboardingProperties {
    private String defaultPassword;
}
