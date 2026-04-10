package com.algomeet.authservice.model;

import com.algomeet.authservice.recovery.PasswordRecoveryStatus;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;


import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "password_recovery_requests")
@Getter
@Setter
public class PasswordRecoveryRequest {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "ticket_id", nullable = false, unique = true, length = 64)
    private String ticketId;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "user_key", columnDefinition = "uuid")
    private UUID userKey;

    @Column(name = "login", nullable = false, length = 255)
    private String login;

    @Column(name = "email", length = 255)
    private String email;

    @Column(name = "tenant_id")
    private Integer tenantId;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private PasswordRecoveryStatus status;

    @Column(name = "reason", length = 1000)
    private String reason;

    @Column(name = "review_notes", length = 2000)
    private String reviewNotes;

    @Column(name = "resolution_notes", length = 2000)
    private String resolutionNotes;

    @Column(name = "reviewed_by", length = 255)
    private String reviewedBy;

    @Column(name = "requested_at", nullable = false)
    private Instant requestedAt;

    @Column(name = "review_started_at")
    private Instant reviewStartedAt;

    @Column(name = "resolved_at")
    private Instant resolvedAt;

    @Column(name = "rejected_at")
    private Instant rejectedAt;

    @Column(name = "expires_at")
    private Instant expiresAt;

    @Column(name = "used_at")
    private Instant usedAt;

    @Version
    private Long version;
}
