package com.algomeet.authservice.service;

import com.algomeet.authservice.client.UserClient;
import com.algomeet.authservice.config.PasswordRecoveryProperties;
import com.algomeet.authservice.dto.UserResponse;
import com.algomeet.authservice.dto.recovery.PasswordRecoveryRequestCreateRequest;
import com.algomeet.authservice.dto.recovery.PasswordRecoveryResetRequest;
import com.algomeet.authservice.dto.recovery.PasswordRecoveryResponse;
import com.algomeet.authservice.dto.recovery.PasswordRecoverySessionRequest;
import com.algomeet.authservice.dto.recovery.PasswordRecoverySessionResponse;
import com.algomeet.authservice.model.PasswordRecoveryRequest;
import com.algomeet.authservice.recovery.PasswordRecoveryStatus;
import com.algomeet.authservice.repository.PasswordRecoveryRequestRepository;
import com.algomeet.authservice.util.JwtUtil;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.Duration;
import java.time.Instant;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class PasswordRecoveryService {

    private static final EnumSet<PasswordRecoveryStatus> ACTIVE_REQUEST_STATUSES =
            EnumSet.of(PasswordRecoveryStatus.REQUESTED, PasswordRecoveryStatus.IN_PROGRESS);

    private final PasswordRecoveryRequestRepository repository;
    private final UserClient userClient;
    private final PasswordEncoder passwordEncoder;
    private final PasswordRecoveryProperties properties;
    private final JwtUtil jwtUtil;

    @Transactional
    public PasswordRecoveryResponse createRequest(PasswordRecoveryRequestCreateRequest request) {
        UserResponse user = findUserOrThrow(request.getLogin());

        repository.findFirstByUserIdAndStatusInOrderByRequestedAtDesc(user.getId(), ACTIVE_REQUEST_STATUSES)
                .ifPresent(existing -> {
                    throw new ResponseStatusException(
                            HttpStatus.CONFLICT,
                            "An active password recovery request already exists for this user"
                    );
                });
        repository.findFirstByUserIdAndStatusInOrderByRequestedAtDesc(user.getId(), List.of(PasswordRecoveryStatus.RESOLVED))
                .ifPresent(existing -> {
                    expireResolvedRequestIfNeeded(existing);
                    if (existing.getStatus() == PasswordRecoveryStatus.RESOLVED && existing.getUsedAt() == null) {
                        throw new ResponseStatusException(
                                HttpStatus.CONFLICT,
                                "An approved password recovery request is already active for this user"
                        );
                    }
                });

        PasswordRecoveryRequest entity = new PasswordRecoveryRequest();
        entity.setTicketId(UUID.randomUUID().toString());
        entity.setUserId(user.getId());
        entity.setUserKey(user.getUserKey());
        entity.setLogin(normalize(request.getLogin()));
        entity.setEmail(user.getEmail());
        entity.setTenantId(user.getTenantId());
        entity.setStatus(PasswordRecoveryStatus.REQUESTED);
        entity.setReason(trimToNull(request.getReason()));
        entity.setRequestedAt(Instant.now());

        repository.save(entity);
        return toResponse(entity, false);
    }

    @Transactional
    public PasswordRecoveryResponse getRequestStatus(String requestId) {
        PasswordRecoveryRequest entity = getByRequestIdOrThrow(requestId);
        expireResolvedRequestIfNeeded(entity);
        return toResponse(entity, false);
    }

    @Transactional
    public List<PasswordRecoveryResponse> listRequests(PasswordRecoveryStatus status) {
        List<PasswordRecoveryRequest> requests = status == null
                ? repository.findAllByOrderByRequestedAtDesc()
                : repository.findByStatusOrderByRequestedAtDesc(status);

        requests.forEach(this::expireResolvedRequestIfNeeded);
        return requests.stream()
                .map(entity -> toResponse(entity, true))
                .toList();
    }

    @Transactional
    public PasswordRecoveryResponse getRequestForAdmin(String requestId) {
        PasswordRecoveryRequest entity = getByRequestIdOrThrow(requestId);
        expireResolvedRequestIfNeeded(entity);
        return toResponse(entity, true);
    }

    @Transactional
    public PasswordRecoveryResponse startReview(String requestId, String adminName, String notes) {
        PasswordRecoveryRequest entity = getByRequestIdOrThrow(requestId);
        expireResolvedRequestIfNeeded(entity);
        requireStatus(entity, PasswordRecoveryStatus.REQUESTED, "Only requested tickets can move to in-progress");

        entity.setStatus(PasswordRecoveryStatus.IN_PROGRESS);
        entity.setReviewStartedAt(Instant.now());
        entity.setReviewedBy(adminName);
        entity.setReviewNotes(trimToNull(notes));
        repository.save(entity);
        return toResponse(entity, true);
    }

    @Transactional
    public PasswordRecoveryResponse approve(String requestId, String adminName, String notes) {
        PasswordRecoveryRequest entity = getByRequestIdOrThrow(requestId);
        expireResolvedRequestIfNeeded(entity);
        if (!(entity.getStatus() == PasswordRecoveryStatus.REQUESTED
                || entity.getStatus() == PasswordRecoveryStatus.IN_PROGRESS)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Only open recovery requests can be approved");
        }

        Instant now = Instant.now();
        entity.setStatus(PasswordRecoveryStatus.RESOLVED);
        entity.setReviewedBy(adminName);
        if (entity.getReviewStartedAt() == null) {
            entity.setReviewStartedAt(now);
        }
        entity.setResolvedAt(now);
        entity.setRejectedAt(null);
        entity.setResolutionNotes(trimToNull(notes));
        entity.setExpiresAt(now.plus(Duration.ofMinutes(properties.getApprovalTtlMinutes())));
        repository.save(entity);
        return toResponse(entity, true);
    }

    @Transactional
    public PasswordRecoveryResponse reject(String requestId, String adminName, String notes) {
        PasswordRecoveryRequest entity = getByRequestIdOrThrow(requestId);
        expireResolvedRequestIfNeeded(entity);
        if (!(entity.getStatus() == PasswordRecoveryStatus.REQUESTED
                || entity.getStatus() == PasswordRecoveryStatus.IN_PROGRESS)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Only open recovery requests can be rejected");
        }

        Instant now = Instant.now();
        entity.setStatus(PasswordRecoveryStatus.REJECTED);
        entity.setReviewedBy(adminName);
        if (entity.getReviewStartedAt() == null) {
            entity.setReviewStartedAt(now);
        }
        entity.setRejectedAt(now);
        entity.setResolutionNotes(trimToNull(notes));
        entity.setExpiresAt(null);
        repository.save(entity);
        return toResponse(entity, true);
    }

    @Transactional
    public PasswordRecoverySessionResponse startRecoverySession(String requestId, PasswordRecoverySessionRequest request) {
        PasswordRecoveryRequest entity = getByRequestIdOrThrow(requestId);
        expireResolvedRequestIfNeeded(entity);

        if (entity.getStatus() != PasswordRecoveryStatus.RESOLVED) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Password recovery is not approved yet");
        }
        if (entity.getUsedAt() != null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "This recovery request has already been used");
        }
        if (!normalize(entity.getLogin()).equals(normalize(request.getLogin()))) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Recovery request does not belong to the supplied login");
        }

        UserResponse user = findUserOrThrow(entity.getLogin());
        return PasswordRecoverySessionResponse.builder()
                .recoveryToken(jwtUtil.generatePasswordRecoveryToken(
                        user,
                        entity.getTicketId(),
                        Duration.ofMinutes(properties.getSessionTtlMinutes())
                ))
                .expiresInSeconds(Duration.ofMinutes(properties.getSessionTtlMinutes()).toSeconds())
                .scope("PASSWORD_RECOVERY")
                .requestId(entity.getTicketId())
                .build();
    }

    @Transactional
    public void resetPassword(String authorizationHeader, PasswordRecoveryResetRequest request) {
        String token = extractBearerToken(authorizationHeader);
        if (!jwtUtil.isTokenValid(token) || !jwtUtil.isPasswordRecoveryToken(token)) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid or expired recovery token");
        }

        String requestId = jwtUtil.extractRequestId(token);
        Long userIdFromToken = jwtUtil.extractUserId(token);

        PasswordRecoveryRequest entity = getByRequestIdOrThrow(requestId);
        expireResolvedRequestIfNeeded(entity);

        if (entity.getStatus() != PasswordRecoveryStatus.RESOLVED) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Password recovery is not approved yet");
        }
        if (entity.getUsedAt() != null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "This recovery ticket has already been used");
        }
        if (userIdFromToken == null || !userIdFromToken.equals(entity.getUserId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Recovery token does not match the recovery request");
        }

        UserResponse user = findUserOrThrow(entity.getLogin());
        if (user.getPassword() != null && passwordEncoder.matches(request.getNewPassword(), user.getPassword())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "New password must be different from current password");
        }

        String hash = passwordEncoder.encode(request.getNewPassword());
        userClient.updatePassword(user.getId(), hash);
        userClient.activateAfterReset(user.getId());

        entity.setUsedAt(Instant.now());
        repository.save(entity);
    }

    private PasswordRecoveryRequest getByRequestIdOrThrow(String requestId) {
        return repository.findByTicketId(requestId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Password recovery ticket not found"));
    }

    private UserResponse findUserOrThrow(String login) {
        try {
            UserResponse user = userClient.getUserByLogin(normalize(login));
            if (user == null || user.getId() == null) {
                throw new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found");
            }
            return user;
        } catch (feign.FeignException.NotFound ex) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found");
        }
    }

    private void expireResolvedRequestIfNeeded(PasswordRecoveryRequest entity) {
        if (entity.getStatus() != PasswordRecoveryStatus.RESOLVED) {
            return;
        }
        if (entity.getUsedAt() != null) {
            return;
        }
        if (entity.getExpiresAt() != null && entity.getExpiresAt().isBefore(Instant.now())) {
            entity.setStatus(PasswordRecoveryStatus.EXPIRED);
            repository.save(entity);
        }
    }

    private void requireStatus(PasswordRecoveryRequest entity, PasswordRecoveryStatus expected, String message) {
        if (entity.getStatus() != expected) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
        }
    }

    private PasswordRecoveryResponse toResponse(PasswordRecoveryRequest entity, boolean adminView) {
        boolean resetAllowed = entity.getStatus() == PasswordRecoveryStatus.RESOLVED
                && entity.getUsedAt() == null
                && (entity.getExpiresAt() == null || entity.getExpiresAt().isAfter(Instant.now()));

        return PasswordRecoveryResponse.builder()
                .requestId(entity.getTicketId())
                .userId(adminView ? entity.getUserId() : null)
                .login(adminView ? entity.getLogin() : null)
                .email(adminView ? entity.getEmail() : null)
                .status(entity.getStatus())
                .reason(adminView ? entity.getReason() : null)
                .reviewNotes(adminView ? entity.getReviewNotes() : null)
                .resolutionNotes(adminView ? entity.getResolutionNotes() : null)
                .reviewedBy(adminView ? entity.getReviewedBy() : null)
                .requestedAt(entity.getRequestedAt())
                .reviewStartedAt(entity.getReviewStartedAt())
                .resolvedAt(entity.getResolvedAt())
                .rejectedAt(entity.getRejectedAt())
                .expiresAt(entity.getExpiresAt())
                .usedAt(entity.getUsedAt())
                .resetAllowed(resetAllowed)
                .recoverySessionAllowed(resetAllowed)
                .nextStep(buildNextStep(entity, resetAllowed))
                .build();
    }

    private String buildNextStep(PasswordRecoveryRequest entity, boolean resetAllowed) {
        return switch (entity.getStatus()) {
            case REQUESTED -> "Your request has been submitted and is waiting for admin review.";
            case IN_PROGRESS -> "Your request is being reviewed by an administrator.";
            case REJECTED -> "Your request was rejected. Please contact your administrator.";
            case EXPIRED -> "Your approved request expired. Please raise a new password recovery request.";
            case RESOLVED -> {
                if (entity.getUsedAt() != null) {
                    yield "Your password has already been reset using this request.";
                }
                if (resetAllowed) {
                    yield "Your request is approved. You can now set a new password.";
                }
                yield "Your request was approved, but the reset window is no longer available.";
            }
        };
    }

    private String normalize(String login) {
        return login == null ? "" : login.trim().toLowerCase(Locale.ROOT);
    }

    private String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private String extractBearerToken(String authorizationHeader) {
        if (authorizationHeader == null || !authorizationHeader.startsWith("Bearer ")) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Missing or invalid Authorization header");
        }
        return authorizationHeader.substring(7);
    }
}
