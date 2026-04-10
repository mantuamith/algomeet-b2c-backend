package com.algomeet.authservice.recovery;

public enum PasswordRecoveryStatus {
    REQUESTED,
    IN_PROGRESS,
    RESOLVED,
    REJECTED,
    EXPIRED
}
