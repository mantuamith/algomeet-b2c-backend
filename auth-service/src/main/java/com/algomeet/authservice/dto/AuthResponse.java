package com.algomeet.authservice.dto;

import com.algomeet.authservice.enums.ResponseCode;
import lombok.*;

import java.time.Instant;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class AuthResponse {

    // ✅ Standard fields
    private boolean success;
    private String code;
    private String message;

    // ✅ Auth-specific
    private UserResponse user;
    private String accessToken;
    private String refreshToken;

    // ✅ FUTURE: Plan awareness (important for your next step)
    private String planCode;

    // ✅ Metadata
    private int status;
    private Instant timestamp;

    // ===============================
    // ✅ SUCCESS (WITH TOKENS)
    // ===============================
    public static AuthResponse success(ResponseCode code,
                                       UserResponse user,
                                       String accessToken,
                                       String refreshToken) {

        return AuthResponse.builder()
                .success(true)
                .code(code.getCode())
                .message(code.getMessage())
                .user(user)
                .accessToken(accessToken)
                .refreshToken(refreshToken)
                .status(code.getHttpStatus())
                .timestamp(Instant.now())
                .build();
    }

    // ===============================
    // ✅ SUCCESS (NO TOKENS)
    // ===============================
    public static AuthResponse success(ResponseCode code, UserResponse user) {
        return AuthResponse.builder()
                .success(true)
                .code(code.getCode())
                .message(code.getMessage())
                .user(user)
                .status(code.getHttpStatus())
                .timestamp(Instant.now())
                .build();
    }

    // ===============================
    // ❌ FAILURE
    // ===============================
    public static AuthResponse failure(ResponseCode code) {
        return AuthResponse.builder()
                .success(false)
                .code(code.getCode())
                .message(code.getMessage())
                .status(code.getHttpStatus())
                .timestamp(Instant.now())
                .build();
    }

    // ===============================
    // ❌ FAILURE (CUSTOM)
    // ===============================
    public static AuthResponse failure(String code, String message, int status) {
        return AuthResponse.builder()
                .success(false)
                .code(code)
                .message(message)
                .status(status)
                .timestamp(Instant.now())
                .build();
    }
}