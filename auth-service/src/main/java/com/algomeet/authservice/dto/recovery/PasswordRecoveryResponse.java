package com.algomeet.authservice.dto.recovery;

import com.algomeet.authservice.recovery.PasswordRecoveryStatus;
import lombok.Builder;
import lombok.Data;

import java.time.Instant;

@Data
@Builder
public class PasswordRecoveryResponse {
    private String requestId;
    private Long userId;
    private String login;
    private String email;
    private PasswordRecoveryStatus status;
    private String reason;
    private String reviewNotes;
    private String resolutionNotes;
    private String reviewedBy;
    private Instant requestedAt;
    private Instant reviewStartedAt;
    private Instant resolvedAt;
    private Instant rejectedAt;
    private Instant expiresAt;
    private Instant usedAt;
    private boolean resetAllowed;
    private boolean recoverySessionAllowed;
    private String nextStep;
}
