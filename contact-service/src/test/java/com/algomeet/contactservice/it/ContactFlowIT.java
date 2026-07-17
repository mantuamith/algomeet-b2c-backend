package com.algomeet.contactservice.it;

import com.algomeet.contactservice.client.UserClient;
import com.algomeet.contactservice.dto.CommonResponse;
import com.algomeet.contactservice.dto.UserDto;
import com.algomeet.contactservice.entity.Contact;
import com.algomeet.contactservice.entity.ContactStatus;
import com.algomeet.contactservice.repository.ContactRepository;
import com.algomeet.notificationservice.service.NotificationService;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.DockerClientFactory;
import org.testcontainers.containers.PostgreSQLContainer;

import javax.crypto.SecretKey;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Base64;
import java.util.Date;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

/**
 * Full-stack integration test: real Postgres (Testcontainers), real Spring context,
 * real HTTP round trip through the actual security filter chain, real ContactService
 * and ContactRepository. The only things stubbed are the two network boundaries this
 * service doesn't own: the Feign client to user-service, and notification publishing.
 *
 * Container lifecycle is managed manually (rather than via @Testcontainers/@Container)
 * so the class can skip itself via Assumptions when Docker isn't reachable, matching
 * the pattern used by meeting-service's AbstractRedisIT.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class ContactFlowIT {

    private static final String JWT_SECRET = "Y0h4TkFxWkd6Um9TTktOVlFobU9naFN3SzY5cWhVY08=";

    private static PostgreSQLContainer<?> postgres;

    private static boolean dockerAvailable() {
        try {
            return DockerClientFactory.instance().isDockerAvailable();
        } catch (Throwable t) {
            return false;
        }
    }

    @BeforeAll
    static void startPostgres() {
        Assumptions.assumeTrue(dockerAvailable(), "Docker not available, skipping ContactFlowIT");
        postgres = new PostgreSQLContainer<>("postgres:15-alpine")
                .withDatabaseName("contacts_it")
                .withUsername("contacts_it")
                .withPassword("contacts_it");
        postgres.start();
    }

    @AfterAll
    static void stopPostgres() {
        if (postgres != null) {
            try { postgres.stop(); } catch (Throwable ignored) { }
            postgres = null;
        }
    }

    @DynamicPropertySource
    static void datasourceProps(DynamicPropertyRegistry r) {
        r.add("spring.datasource.url", () -> postgres != null ? postgres.getJdbcUrl() : "jdbc:postgresql://localhost:5432/unavailable");
        r.add("spring.datasource.username", () -> postgres != null ? postgres.getUsername() : "unavailable");
        r.add("spring.datasource.password", () -> postgres != null ? postgres.getPassword() : "unavailable");
        r.add("spring.datasource.driverClassName", () -> "org.postgresql.Driver");
        r.add("spring.jpa.hibernate.ddl-auto", () -> "update");
    }

    @LocalServerPort
    int port;

    @Autowired
    TestRestTemplate rest;

    @Autowired
    ContactRepository contactRepository;

    @MockBean
    UserClient userClient;

    @MockBean
    NotificationService notificationService;

    private final UUID userAKey = UUID.randomUUID();
    private final UUID userBKey = UUID.randomUUID();
    private static final String USER_A_EMAIL = "user-a@example.com";
    private static final String USER_B_EMAIL = "user-b@example.com";

    @BeforeEach
    void stubUserService() {
        UserDto userA = dto(userAKey, "usera", USER_A_EMAIL);
        UserDto userB = dto(userBKey, "userb", USER_B_EMAIL);

        when(userClient.exact(anyString())).thenAnswer(inv -> {
            String q = ((String) inv.getArgument(0)).trim();
            if (q.equalsIgnoreCase(USER_A_EMAIL) || q.equalsIgnoreCase(userAKey.toString())) return userA;
            if (q.equalsIgnoreCase(USER_B_EMAIL) || q.equalsIgnoreCase(userBKey.toString())) return userB;
            return null;
        });

        when(userClient.getUsersByKeys(anyList())).thenAnswer(inv -> {
            List<UUID> keys = inv.getArgument(0);
            return keys.stream()
                    .map(k -> k.equals(userAKey) ? userA : k.equals(userBKey) ? userB : null)
                    .filter(java.util.Objects::nonNull)
                    .toList();
        });

        // UserClient.byKey() is a default interface method (byKey -> exact(key.toString())).
        // Mockito does not fall through to default method bodies on unstubbed calls, so it
        // must be stubbed explicitly or it silently returns null.
        when(userClient.byKey(any())).thenAnswer(inv -> {
            UUID k = inv.getArgument(0);
            return k.equals(userAKey) ? userA : k.equals(userBKey) ? userB : null;
        });

        org.mockito.Mockito.doNothing().when(notificationService).sendPush(any());
    }

    private static UserDto dto(UUID key, String username, String email) {
        UserDto d = new UserDto();
        d.setId(1L);
        d.setUserKey(key.toString());
        d.setUsername(username);
        d.setEmail(email);
        return d;
    }

    private String jwtFor(UUID userKey, String email, String username) {
        SecretKey key = Keys.hmacShaKeyFor(Base64.getDecoder().decode(JWT_SECRET));
        Instant now = Instant.now();
        return Jwts.builder()
                .setSubject(email)
                .claim("username", username)
                .claim("user_key", userKey.toString())
                .claim("tenantId", 0)
                .setIssuedAt(Date.from(now))
                .setExpiration(Date.from(now.plus(1, ChronoUnit.HOURS)))
                .signWith(key)
                .compact();
    }

    private HttpHeaders authHeaders(String token) {
        HttpHeaders h = new HttpHeaders();
        h.setContentType(MediaType.APPLICATION_JSON);
        h.setBearerAuth(token);
        return h;
    }

    private String api(String path) {
        return "http://localhost:" + port + path;
    }

    @Test
    void fullContactLifecycle_requestAcceptListRemove() {
        String tokenA = jwtFor(userAKey, USER_A_EMAIL, "usera");
        String tokenB = jwtFor(userBKey, USER_B_EMAIL, "userb");

        // 1) A sends a contact request to B over real HTTP
        ResponseEntity<CommonResponse> sendResp = rest.exchange(
                api("/api/contacts/request?receiverId=" + USER_B_EMAIL),
                HttpMethod.POST,
                new HttpEntity<>(authHeaders(tokenA)),
                CommonResponse.class);
        assertThat(sendResp.getStatusCode()).isEqualTo(HttpStatus.OK);

        // Assert real row landed in real Postgres, not just a 200
        Optional<Contact> pending = contactRepository.findByUserKeyAndContactUserKey(userAKey, userBKey);
        assertThat(pending).isPresent();
        assertThat(pending.get().getStatus()).isEqualTo(ContactStatus.PENDING);

        // 2) B sees the pending request
        ResponseEntity<CommonResponse> pendingResp = rest.exchange(
                api("/api/contacts/pending-requests"),
                HttpMethod.GET,
                new HttpEntity<>(authHeaders(tokenB)),
                CommonResponse.class);
        assertThat(pendingResp.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat((List<?>) pendingResp.getBody().getData()).hasSize(1);

        // 3) B accepts
        ResponseEntity<CommonResponse> acceptResp = rest.exchange(
                api("/api/contacts/accept?senderId=" + USER_A_EMAIL),
                HttpMethod.POST,
                new HttpEntity<>(authHeaders(tokenB)),
                CommonResponse.class);
        assertThat(acceptResp.getStatusCode()).isEqualTo(HttpStatus.OK);

        // Both directions should now be ACCEPTED in real Postgres
        assertThat(contactRepository.findByUserKeyAndContactUserKey(userAKey, userBKey))
                .hasValueSatisfying(c -> assertThat(c.getStatus()).isEqualTo(ContactStatus.ACCEPTED));
        assertThat(contactRepository.findByUserKeyAndContactUserKey(userBKey, userAKey))
                .hasValueSatisfying(c -> assertThat(c.getStatus()).isEqualTo(ContactStatus.ACCEPTED));

        // 4) A's contact list now contains B
        ResponseEntity<CommonResponse> listResp = rest.exchange(
                api("/api/contacts"),
                HttpMethod.GET,
                new HttpEntity<>(authHeaders(tokenA)),
                CommonResponse.class);
        assertThat(listResp.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat((List<?>) listResp.getBody().getData()).hasSize(1);

        // 5) A removes B
        ResponseEntity<CommonResponse> removeResp = rest.exchange(
                api("/api/contacts/remove?contactUserId=" + USER_B_EMAIL),
                HttpMethod.DELETE,
                new HttpEntity<>(authHeaders(tokenA)),
                CommonResponse.class);
        assertThat(removeResp.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(contactRepository.findByUserKeyAndContactUserKey(userAKey, userBKey)).isEmpty();
        assertThat(contactRepository.findByUserKeyAndContactUserKey(userBKey, userAKey)).isEmpty();
    }

    @Test
    void searchEndpoint_requiresAuthentication() {
        ResponseEntity<String> resp = rest.exchange(
                api("/api/contacts/search?query=" + USER_B_EMAIL),
                HttpMethod.GET,
                new HttpEntity<>(new HttpHeaders()),
                String.class);
        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }
}
