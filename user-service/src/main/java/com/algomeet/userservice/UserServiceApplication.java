package com.algomeet.userservice;

import com.algomeet.userservice.bootstrap.BootstrapProperties;
//import com.algomeet.userservice.config.LicenseProperties;
import com.algomeet.userservice.config.LicenseProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

@SpringBootApplication
@EnableConfigurationProperties({BootstrapProperties.class, LicenseProperties.class})
public class UserServiceApplication {
    public static void main(String[] args) {
        SpringApplication.run(UserServiceApplication.class, args);
    }
}
