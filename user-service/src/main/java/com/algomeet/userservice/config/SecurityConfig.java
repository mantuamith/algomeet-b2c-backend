package com.algomeet.userservice.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.web.SecurityFilterChain;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.KeyFactory;
import java.security.interfaces.RSAPublicKey;
import java.security.spec.X509EncodedKeySpec;
import java.util.Base64;

@Configuration
@EnableMethodSecurity
public class SecurityConfig {

    private static final String JWT_PUBLIC_KEY_PATH =
            "/etc/algomeet/keys/algoframe-key-2025-01.pub.der";

    @Value("${spring.security.oauth2.resourceserver.jwt.secret-key}")
    private String jwtSecret;

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {

        http
                .csrf(csrf -> csrf.disable())

                .authorizeHttpRequests(auth -> auth

                        // Service-to-service calls
                        .requestMatchers("/internal/**").permitAll()

                        // Auth service may call these
                        .requestMatchers("/auth/**").permitAll()

                        // Admin APIs require JWT
                        .requestMatchers("/api/admin/**").authenticated()

                        // Everything else requires JWT
                        .anyRequest().authenticated()
                )

                .formLogin(form -> form.disable())
                .httpBasic(httpBasic -> httpBasic.disable())

                .oauth2ResourceServer(oauth -> oauth
                        .jwt(jwt -> jwt.jwtAuthenticationConverter(jwtAuthenticationConverter()))
                );

        return http.build();
    }

    /**
     * JWT Decoder using RSA public key
     */
//    @Bean
//    public JwtDecoder jwtDecoder() throws Exception {
//
//        byte[] keyBytes = Files.readAllBytes(Path.of(JWT_PUBLIC_KEY_PATH));
//
//        X509EncodedKeySpec spec = new X509EncodedKeySpec(keyBytes);
//
//        RSAPublicKey publicKey =
//                (RSAPublicKey) KeyFactory.getInstance("RSA").generatePublic(spec);
//
//        return NimbusJwtDecoder.withPublicKey(publicKey).build();
//    }

    @Bean
    public JwtDecoder jwtDecoder() {

        byte[] decodedKey = Base64.getDecoder().decode(jwtSecret);

        SecretKey key = new SecretKeySpec(decodedKey, "HmacSHA256");

        return NimbusJwtDecoder.withSecretKey(key).build();
    }

    /**
     * Convert JWT role claim → Spring Security ROLE_
     */
    @Bean
    public JwtAuthenticationConverter jwtAuthenticationConverter() {

        JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(new RoleClaimConverter());

        return converter;
    }
}