package com.algomeet.authservice.dto;

import com.algomeet.authservice.qr.QrLoginStatus;
import lombok.Builder;
import lombok.Data;

import java.time.Instant;

@Data
@Builder
public class QrLoginSessionResponse {
    private String pairingCode;
    private String qrPayload;
    private String webDeviceId;
    private String webDeviceName;
    private QrLoginStatus status;
    private Instant expiresAt;
    private Instant approvedAt;
    private int pollIntervalSeconds;
    private UserResponse user;
    private String accessToken;
    private String refreshToken;
}
