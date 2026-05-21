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
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.server.ResponseStatusException;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class QrLoginService {

    private final AuthProperties authProperties;
    private final QrLoginSessionStore sessionStore;
    private final UserLookupService userLookupService;
    private final AuthService authService;
    private final SidCache sidCache;

    public QrLoginSessionResponse createSession(QrLoginSessionRequest request) {
        Instant now = Instant.now();
        QrLoginSession session = QrLoginSession.builder()
                .pairingCode(UUID.randomUUID().toString())
                .webDeviceId(request.getDeviceId().trim())
                .webDeviceName(request.getDeviceName())
                .status(QrLoginStatus.PENDING)
                .createdAt(now)
                .expiresAt(now.plusSeconds(qrTtlSeconds()))
                .build();

        sessionStore.save(session, sessionRetention(session));
        return toResponse(session, true, false);
    }

    public QrLoginSessionResponse getStatus(String pairingCode) {
        QrLoginSession session = getRequiredSession(pairingCode);
        if (isExpired(session)) {
            session.setStatus(QrLoginStatus.EXPIRED);
            sessionStore.save(session, sessionRetention(session));
            return toResponse(session, true, false);
        }

        QrLoginSessionResponse response = toResponse(session, true, session.getStatus() == QrLoginStatus.APPROVED);
        if (session.getStatus() == QrLoginStatus.APPROVED) {
            sessionStore.delete(pairingCode);
        }
        return response;
    }

    public QrLoginSessionResponse resolveSession(String pairingCode, String approverLogin, boolean approve) {
        QrLoginSession session = getRequiredSession(pairingCode);
        if (isExpired(session)) {
            session.setStatus(QrLoginStatus.EXPIRED);
            sessionStore.save(session, sessionRetention(session));
            return toResponse(session, false, false);
        }
        if (session.getStatus() != QrLoginStatus.PENDING) {
            return toResponse(session, false, false);
        }

        if (!approve) {
            session.setStatus(QrLoginStatus.REJECTED);
            session.setApprovedAt(Instant.now());
            session.setApprovedByLogin(approverLogin);
            sessionStore.save(session, sessionRetention(session));
            return toResponse(session, false, false);
        }

        UserResponse user = userLookupService.findByLoginOr404(approverLogin);
        String sid = sidCache.getCurrentSid(user.getEmail());
        if (!StringUtils.hasText(sid)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "The approving session is no longer active");
        }

        AuthResponse tokens = authService.issueCompanionTokensFor(user, sid);
        if (!tokens.isSuccess() || !StringUtils.hasText(tokens.getAccessToken())) {
            throw new ResponseStatusException(HttpStatus.valueOf(tokens.getStatus()), tokens.getMessage());
        }

        session.setStatus(QrLoginStatus.APPROVED);
        session.setApprovedAt(Instant.now());
        session.setApprovedByUserId(user.getId());
        session.setApprovedByLogin(user.getEmail());
        session.setUser(sanitizeUser(user));
        session.setAccessToken(tokens.getAccessToken());
        session.setRefreshToken(tokens.getRefreshToken());
        sessionStore.save(session, sessionRetention(session));
        return toResponse(session, false, false);
    }

    private QrLoginSession getRequiredSession(String pairingCode) {
        if (!StringUtils.hasText(pairingCode)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "pairingCode is required");
        }
        return sessionStore.find(pairingCode)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "QR login session not found"));
    }

    private QrLoginSessionResponse toResponse(QrLoginSession session, boolean includePayload, boolean includeTokens) {
        return QrLoginSessionResponse.builder()
                .pairingCode(session.getPairingCode())
                .qrPayload(includePayload ? qrPayload(session.getPairingCode()) : null)
                .webDeviceId(session.getWebDeviceId())
                .webDeviceName(session.getWebDeviceName())
                .status(session.getStatus())
                .expiresAt(session.getExpiresAt())
                .approvedAt(session.getApprovedAt())
                .pollIntervalSeconds(authProperties.getAuth().getQr().getPollIntervalSeconds())
                .user(session.getUser())
                .accessToken(includeTokens ? session.getAccessToken() : null)
                .refreshToken(includeTokens ? session.getRefreshToken() : null)
                .build();
    }

    private boolean isExpired(QrLoginSession session) {
        return session.getExpiresAt() != null && Instant.now().isAfter(session.getExpiresAt());
    }

    private String qrPayload(String pairingCode) {
        return authProperties.getAuth().getQr().getPayloadPrefix() + pairingCode;
    }

    private Duration sessionRetention(QrLoginSession session) {
        Instant cleanupAt = session.getExpiresAt().plusSeconds(300L);
        Duration remaining = Duration.between(Instant.now(), cleanupAt);
        if (remaining.isNegative() || remaining.isZero()) {
            return Duration.ofSeconds(60);
        }
        return remaining;
    }

    private long qrTtlSeconds() {
        return authProperties.getAuth().getQr().getTtlSeconds();
    }

    private UserResponse sanitizeUser(UserResponse user) {
        return UserResponse.builder()
                .id(user.getId())
                .username(user.getUsername())
                .email(user.getEmail())
                .phone(user.getPhone())
                .role(user.getRole())
                .enabled(user.isEnabled())
                .loginTypePolicy(user.getLoginTypePolicy())
                .activeDeviceId(user.getActiveDeviceId())
                .userKey(user.getUserKey())
                .departmentName(user.getDepartmentName())
                .deviceToken(user.getDeviceToken())
                .deviceType(user.getDeviceType())
                .tenantId(user.getTenantId())
                .lang(user.getLang())
                .passwordResetRequired(user.getPasswordResetRequired())
                .accountStatus(user.getAccountStatus())
                .build();
    }
}
