package com.algomeet.authservice.dto.recovery;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class PasswordRecoverySessionResponse {
    private String recoveryToken;
    private long expiresInSeconds;
    private String scope;
    private String requestId;
}
