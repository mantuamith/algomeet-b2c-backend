package com.algomeet.authservice.qr;

import com.algomeet.authservice.dto.UserResponse;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class QrLoginSession {
    private String pairingCode;
    private String webDeviceId;
    private String webDeviceName;
    private QrLoginStatus status;
    private Instant createdAt;
    private Instant expiresAt;
    private Instant approvedAt;
    private Long approvedByUserId;
    private String approvedByLogin;
    private UserResponse user;
    private String accessToken;
    private String refreshToken;
}
