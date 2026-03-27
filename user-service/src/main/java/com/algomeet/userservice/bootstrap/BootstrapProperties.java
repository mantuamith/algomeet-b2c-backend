package com.algomeet.userservice.bootstrap;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

@Getter
@Setter
@ConfigurationProperties(prefix = "algomeet.bootstrap")
public class BootstrapProperties {

    private boolean enabled = true;

    private Integer tenantId = 0;

    private Admin admin = new Admin();

    @Getter
    @Setter
    public static class Admin {

        private String username;

        private String email;

        private String password;

        private String departmentName;

        private String firstName = "System";

        private String lastName = "Administrator";

        private String lang = "en";
    }
}