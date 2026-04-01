package com.algomeet.meetservice.service;

import com.algomeet.meetservice.config.AlgomeetJwtProps;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Base64;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class AlgomeetJwtServiceTest {

    @Test
    void generateForRoom_includesFeaturesClaimInContext() {
        AlgomeetJwtProps props = new AlgomeetJwtProps();
        props.setAppId("algomeet-app");
        props.setIssuer("algomeet");
        props.setSub("meet.algomeet.local");
        props.setSecretBase64(Base64.getEncoder().encodeToString(
                "01234567890123456789012345678901".getBytes(StandardCharsets.UTF_8)));
        Map<String, Object> configuredFeatures = new LinkedHashMap<>();
        configuredFeatures.put("file-upload", true);
        configuredFeatures.put("screen-share", false);
        props.setFeatures(configuredFeatures);

        AlgomeetJwtService service = new AlgomeetJwtService();
        ReflectionTestUtils.setField(service, "props", props);

        AlgomeetJwtService.JwtBundle token = service.generateForRoom(
                "room-1",
                "user-1",
                "Test User",
                "user@example.com",
                false,
                Duration.ofMinutes(5)
        );

        Claims claims = Jwts.parserBuilder()
                .setSigningKey(Keys.hmacShaKeyFor(Base64.getDecoder().decode(props.getSecretBase64())))
                .build()
                .parseClaimsJws(token.token())
                .getBody();

        assertThat(claims.get("room", String.class)).isEqualTo("room-1");

        @SuppressWarnings("unchecked")
        Map<String, Object> context = claims.get("context", Map.class);
        assertThat(context).containsKey("features");

        @SuppressWarnings("unchecked")
        Map<String, Object> features = (Map<String, Object>) context.get("features");
        assertThat(features)
                .containsEntry("file-upload", true)
                .containsEntry("screen-share", false);
    }
}
