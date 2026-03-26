package com.algomeet.authservice.dto;

import com.algomeet.authservice.enums.ResponseCode;
import lombok.*;

import java.time.Instant;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class CommonResponse<T> {

    // ✅ Standard envelope
    private boolean success;
    private String code;
    private String message;
    private int status;

    // ✅ Generic payload (can be anything)
    private T data;

    // ✅ Metadata
    private Instant timestamp;

    // ===============================
    // ✅ SUCCESS
    // ===============================
    public static <T> CommonResponse<T> success(ResponseCode rc, T data) {
        return CommonResponse.<T>builder()
                .success(true)
                .code(rc.getCode())
                .message(rc.getMessage())
                .status(rc.getHttpStatus())
                .data(data)
                .timestamp(Instant.now())
                .build();
    }

    // ===============================
    // ❌ FAILURE
    // ===============================
    public static <T> CommonResponse<T> failure(ResponseCode rc) {
        return CommonResponse.<T>builder()
                .success(false)
                .code(rc.getCode())
                .message(rc.getMessage())
                .status(rc.getHttpStatus())
                .timestamp(Instant.now())
                .build();
    }

    public static <T> CommonResponse<T> failure(String code, String message, int status) {
        return CommonResponse.<T>builder()
                .success(false)
                .code(code)
                .message(message)
                .status(status)
                .timestamp(Instant.now())
                .build();
    }
}