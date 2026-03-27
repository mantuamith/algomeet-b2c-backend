package com.algomeet.userservice.dto;

import com.algomeet.userservice.enums.ResponseCode;
import lombok.*;

import java.time.Instant;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ApiResponse<T> {

    // ✅ Standard fields
    private boolean success;
    private String code;
    private String message;
    private T data;

    // ✅ Metadata
    private int status;
    private Instant timestamp;

    // ===============================
    // ✅ SUCCESS
    // ===============================
    public static <T> ApiResponse<T> success(ResponseCode code, T data) {
        return ApiResponse.<T>builder()
                .success(true)
                .code(code.getCode())
                .message(code.getMessage())
                .data(data)
                .status(code.getHttpStatus())
                .timestamp(Instant.now())
                .build();
    }

    // ===============================
    // ✅ CREATED
    // ===============================
    public static <T> ApiResponse<T> created(ResponseCode code, T data) {
        return ApiResponse.<T>builder()
                .success(true)
                .code(code.getCode())
                .message(code.getMessage())
                .data(data)
                .status(code.getHttpStatus()) // usually 201 from enum
                .timestamp(Instant.now())
                .build();
    }

    // ===============================
    // ❌ FAILURE
    // ===============================
    public static <T> ApiResponse<T> failure(ResponseCode code) {
        return ApiResponse.<T>builder()
                .success(false)
                .code(code.getCode())
                .message(code.getMessage())
                .data(null)
                .status(code.getHttpStatus())
                .timestamp(Instant.now())
                .build();
    }

    public static <T> ApiResponse<T> failure(String code, String message, int status) {
        return ApiResponse.<T>builder()
                .success(false)
                .code(code)
                .message(message)
                .data(null)
                .status(status)
                .timestamp(Instant.now())
                .build();
    }


}