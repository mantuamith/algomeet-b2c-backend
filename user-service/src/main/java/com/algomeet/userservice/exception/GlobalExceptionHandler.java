package com.algomeet.userservice.exception;

import com.algomeet.userservice.dto.ApiResponse;
import com.algomeet.userservice.enums.ResponseCode;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    // ---------------- NOT FOUND ----------------
    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<ApiResponse<Void>> handleNotFound(ResourceNotFoundException ex) {
        return build(HttpStatus.NOT_FOUND, ex.getMessage());
    }

    // ---------------- BAD REQUEST ----------------
    @ExceptionHandler(BadRequestException.class)
    public ResponseEntity<ApiResponse<Void>> handleBadRequest(BadRequestException ex) {
        return build(HttpStatus.BAD_REQUEST, ex.getMessage());
    }

    // ---------------- LICENSE ----------------
    @ExceptionHandler(LicenseException.class)
    public ResponseEntity<ApiResponse<Void>> handleLicense(LicenseException ex) {
        return build(HttpStatus.PAYMENT_REQUIRED, ex.getMessage());
    }

    // ---------------- VALIDATION ----------------
    @ExceptionHandler(org.springframework.web.bind.MethodArgumentNotValidException.class)
    public ResponseEntity<ApiResponse<Void>> handleValidationException(
            org.springframework.web.bind.MethodArgumentNotValidException ex) {

        String message = ex.getBindingResult()
                .getFieldErrors()
                .stream()
                .findFirst()
                .map(err -> err.getField() + " : " + err.getDefaultMessage())
                .orElse("Validation error");

        return build(HttpStatus.BAD_REQUEST, message);
    }

    // ---------------- UNAUTHORIZED ----------------
    @ExceptionHandler(org.springframework.security.access.AccessDeniedException.class)
    public ResponseEntity<ApiResponse<Void>> handleAccessDenied(Exception ex) {
        return build(HttpStatus.FORBIDDEN, "Access denied");
    }

    // ---------------- GENERIC ----------------
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiResponse<Void>> handleGeneric(Exception ex) {

        log.error("Unhandled exception", ex);

        return build(HttpStatus.INTERNAL_SERVER_ERROR, "Internal server error");
    }

    // ===============================
    // ✅ BUILDER (FOR STRING MESSAGE)
    // ===============================
    private ResponseEntity<ApiResponse<Void>> build(HttpStatus status, String message) {
        return ResponseEntity.status(status)
                .body(ApiResponse.failure("ERROR", message, status.value()));
    }

    // ===============================
    // ✅ BUILDER (FOR RESPONSE CODE)
    // ===============================
    private ResponseEntity<ApiResponse<Void>> build(ResponseCode code) {
        return ResponseEntity.status(code.getHttpStatus())
                .body(ApiResponse.failure(code));
    }
}