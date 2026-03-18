package com.algomeet.userservice.exception;

import com.algomeet.userservice.dto.ApiResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    // ---------------- NOT FOUND ----------------
    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<ApiResponse<Void>> handleNotFound(ResourceNotFoundException ex) {

        return buildResponse(404, ex.getMessage());
    }

    // ---------------- BAD REQUEST ----------------
    @ExceptionHandler(BadRequestException.class)
    public ResponseEntity<ApiResponse<Void>> handleBadRequest(BadRequestException ex) {

        return buildResponse(400, ex.getMessage());
    }

    // ---------------- LICENSE ----------------
    @ExceptionHandler(LicenseException.class)
    public ResponseEntity<ApiResponse<Void>> handleLicense(LicenseException ex) {

        return buildResponse(402, ex.getMessage());
    }

    // ---------------- GENERIC ----------------
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiResponse<Void>> handleGeneric(Exception ex) {

        log.error("Unhandled exception", ex);

        return buildResponse(500, "Internal server error");
    }

    // ---------------- COMMON BUILDER ----------------
    private ResponseEntity<ApiResponse<Void>> buildResponse(int status, String message) {

        ApiResponse<Void> response = ApiResponse.<Void>builder()
                .success(false)
                .message(message)
                .data(null)
                .status(status)
                .timestamp(Instant.now())
                .build();

        return ResponseEntity.status(status).body(response);
    }
}