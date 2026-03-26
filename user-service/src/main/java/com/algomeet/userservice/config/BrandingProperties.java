package com.algomeet.userservice.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Getter
@Setter
@Configuration
@ConfigurationProperties(prefix = "algomeet.branding")
public class BrandingProperties {

    private String storagePath;
    private String logoFileName;
    private String brandName;
    private String publicUrl;
}