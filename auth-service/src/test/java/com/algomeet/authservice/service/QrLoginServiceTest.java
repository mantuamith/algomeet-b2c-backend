package com.algomeet.authservice.service;

import com.algomeet.authservice.config.AuthProperties;
import com.algomeet.authservice.dto.AuthResponse;
import com.algomeet.authservice.dto.QrLoginSessionRequest;
import com.algomeet.authservice.dto.QrLoginSessionResponse;
import com.algomeet.authservice.dto.UserResponse;
import com.algomeet.authservice.qr.QrLoginSession;
import com.algomeet.authservice.qr.QrLoginSessionStore;
import com.algomeet.authservice.qr.QrLoginStatus;
import com.algomeet.authservice.session.SidCache;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class QrLoginServiceTest {

    private InMemoryQrLoginSessionStore sessionStore;
    private StubUserLookupService userLookupService;
    private StubAuthService authService;
    private StubSidCache sidCache;
    private QrLoginService qrLoginService;

    @BeforeEach
    void setUp() {
        AuthProperties properties = new AuthProperties();
        properties.getAuth().getQr().setTtlSeconds(120);
        properties.getAuth().getQr().setPollIntervalSeconds(2);
        properties.getAuth().getQr().setPayloadPrefix("algomeet://login/qr?code=");

        sessionStore = new InMemoryQrLoginSessionStore();
        userLookupService = new StubUserLookupService();
        authService = new StubAuthService();
        sidCache = new StubSidCache();

        qrLoginService = new QrLoginService(properties, sessionStore, userLookupService, authService, sidCache);
    }

    @Test
    void createSessionStoresPendingPairing() {
        QrLoginSessionRequest request = new QrLoginSessionRequest();
        request.setDeviceId("web-01");
        request.setDeviceName("Chrome on macOS");

        QrLoginSessionResponse response = qrLoginService.createSession(request);

        assertEquals(QrLoginStatus.PENDING, response.getStatus());
        assertEquals("web-01", response.getWebDeviceId());
        assertEquals("Chrome on macOS", response.getWebDeviceName());
        assertTrue(response.getQrPayload().startsWith("algomeet://login/qr?code="));
        assertNotNull(response.getPairingCode());
        assertNotNull(sessionStore.lastSaved);
        assertTrue(sessionStore.lastTtl.compareTo(Duration.ZERO) > 0);
    }

    @Test
    void resolveSessionApprovesUsingCurrentSid() {
        UserResponse user = UserResponse.builder()
                .id(7L)
                .email("mobile@example.com")
                .username("mobile")
                .userKey(UUID.randomUUID())
                .build();

        sessionStore.sessions.put("pair-123", QrLoginSession.builder()
                .pairingCode("pair-123")
                .webDeviceId("web-01")
                .status(QrLoginStatus.PENDING)
                .createdAt(Instant.now())
                .expiresAt(Instant.now().plusSeconds(60))
                .build());

        userLookupService.user = user;
        sidCache.sid = "sid-1";
        authService.response = AuthResponse.builder()
                .success(true)
                .status(200)
                .user(user)
                .accessToken("access-token")
                .refreshToken("refresh-token")
                .build();

        QrLoginSessionResponse response = qrLoginService.resolveSession("pair-123", "mobile@example.com", true);

        assertEquals(QrLoginStatus.APPROVED, response.getStatus());
        assertNull(response.getAccessToken());
        assertNull(response.getRefreshToken());
        assertEquals(QrLoginStatus.APPROVED, sessionStore.lastSaved.getStatus());
        assertEquals("access-token", sessionStore.lastSaved.getAccessToken());
        assertEquals("refresh-token", sessionStore.lastSaved.getRefreshToken());
    }

    @Test
    void getStatusReturnsApprovedTokensAndConsumesSession() {
        sessionStore.sessions.put("pair-999", QrLoginSession.builder()
                .pairingCode("pair-999")
                .webDeviceId("web-01")
                .status(QrLoginStatus.APPROVED)
                .createdAt(Instant.now())
                .expiresAt(Instant.now().plusSeconds(60))
                .approvedAt(Instant.now())
                .accessToken("access-token")
                .refreshToken("refresh-token")
                .build());

        QrLoginSessionResponse response = qrLoginService.getStatus("pair-999");

        assertEquals(QrLoginStatus.APPROVED, response.getStatus());
        assertEquals("access-token", response.getAccessToken());
        assertEquals("refresh-token", response.getRefreshToken());
        assertEquals("pair-999", sessionStore.lastDeletedPairingCode);
    }

    private static final class InMemoryQrLoginSessionStore extends QrLoginSessionStore {
        private final Map<String, QrLoginSession> sessions = new HashMap<>();
        private QrLoginSession lastSaved;
        private Duration lastTtl;
        private String lastDeletedPairingCode;

        private InMemoryQrLoginSessionStore() {
            super(null, null);
        }

        @Override
        public void save(QrLoginSession session, Duration ttl) {
            sessions.put(session.getPairingCode(), session);
            lastSaved = session;
            lastTtl = ttl;
        }

        @Override
        public Optional<QrLoginSession> find(String pairingCode) {
            return Optional.ofNullable(sessions.get(pairingCode));
        }

        @Override
        public void delete(String pairingCode) {
            sessions.remove(pairingCode);
            lastDeletedPairingCode = pairingCode;
        }
    }

    private static final class StubUserLookupService extends UserLookupService {
        private UserResponse user;

        private StubUserLookupService() {
            super(null);
        }

        @Override
        public UserResponse findByLoginOr404(String login) {
            return user;
        }
    }

    private static final class StubAuthService extends AuthService {
        private AuthResponse response;

        private StubAuthService() {
            super(null, null, null, null, null, null, null);
        }

        @Override
        public AuthResponse issueCompanionTokensFor(UserResponse user, String sid) {
            return response;
        }
    }

    private static final class StubSidCache extends SidCache {
        private String sid;

        private StubSidCache() {
            super(null);
        }

        @Override
        public String getCurrentSid(String email) {
            return sid;
        }
    }
}
