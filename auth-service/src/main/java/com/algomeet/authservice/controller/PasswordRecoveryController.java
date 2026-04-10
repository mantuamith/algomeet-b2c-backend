package com.algomeet.authservice.controller;

import com.algomeet.authservice.dto.AuthResponse;
import com.algomeet.authservice.dto.CommonResponse;
import com.algomeet.authservice.dto.recovery.PasswordRecoveryAdminActionRequest;
import com.algomeet.authservice.dto.recovery.PasswordRecoveryRequestCreateRequest;
import com.algomeet.authservice.dto.recovery.PasswordRecoveryResetRequest;
import com.algomeet.authservice.dto.recovery.PasswordRecoveryResponse;
import com.algomeet.authservice.dto.recovery.PasswordRecoverySessionRequest;
import com.algomeet.authservice.dto.recovery.PasswordRecoverySessionResponse;
import com.algomeet.authservice.enums.ResponseCode;
import com.algomeet.authservice.recovery.PasswordRecoveryStatus;
import com.algomeet.authservice.service.PasswordRecoveryService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequiredArgsConstructor
public class PasswordRecoveryController {

    private final PasswordRecoveryService passwordRecoveryService;

    @PostMapping("/auth/password/recovery-requests")
    public ResponseEntity<CommonResponse<PasswordRecoveryResponse>> createRequest(
            @Valid @RequestBody PasswordRecoveryRequestCreateRequest request
    ) {
        return ResponseEntity.ok(
                CommonResponse.success(
                        ResponseCode.AUTH_PASSWORD_RECOVERY_REQUEST_CREATED,
                        passwordRecoveryService.createRequest(request)
                )
        );
    }

    @GetMapping("/auth/password/recovery-requests/{ticketId}")
    public ResponseEntity<CommonResponse<PasswordRecoveryResponse>> getStatus(@PathVariable String ticketId) {
        return ResponseEntity.ok(
                CommonResponse.success(
                        ResponseCode.AUTH_PASSWORD_RECOVERY_STATUS,
                        passwordRecoveryService.getRequestStatus(ticketId)
                )
        );
    }

    @PostMapping("/auth/password/recovery-requests/{ticketId}/session")
    public ResponseEntity<CommonResponse<PasswordRecoverySessionResponse>> startRecoverySession(
            @PathVariable String ticketId,
            @Valid @RequestBody PasswordRecoverySessionRequest request
    ) {
        return ResponseEntity.ok(
                CommonResponse.success(
                        ResponseCode.AUTH_PASSWORD_RECOVERY_SESSION_CREATED,
                        passwordRecoveryService.startRecoverySession(ticketId, request)
                )
        );
    }

    @PostMapping("/auth/password/recovery/reset")
    public ResponseEntity<AuthResponse> resetPassword(
            @RequestHeader("Authorization") String authorizationHeader,
            @Valid @RequestBody PasswordRecoveryResetRequest request
    ) {
        passwordRecoveryService.resetPassword(authorizationHeader, request);
        return ResponseEntity.ok(AuthResponse.success(ResponseCode.AUTH_PASSWORD_RECOVERY_RESET_SUCCESS, null));
    }

    @GetMapping("/auth/admin/password/recovery-requests")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','SA','ADMIN')")
    public ResponseEntity<CommonResponse<List<PasswordRecoveryResponse>>> listRequests(
            @RequestParam(value = "status", required = false) PasswordRecoveryStatus status
    ) {
        return ResponseEntity.ok(
                CommonResponse.success(
                        ResponseCode.AUTH_PASSWORD_RECOVERY_STATUS,
                        passwordRecoveryService.listRequests(status)
                )
        );
    }

    @GetMapping("/auth/admin/password/recovery-requests/{ticketId}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','SA','ADMIN')")
    public ResponseEntity<CommonResponse<PasswordRecoveryResponse>> getForAdmin(@PathVariable String ticketId) {
        return ResponseEntity.ok(
                CommonResponse.success(
                        ResponseCode.AUTH_PASSWORD_RECOVERY_STATUS,
                        passwordRecoveryService.getRequestForAdmin(ticketId)
                )
        );
    }

    @PostMapping("/auth/admin/password/recovery-requests/{ticketId}/start-review")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','SA','ADMIN')")
    public ResponseEntity<CommonResponse<PasswordRecoveryResponse>> startReview(
            @PathVariable String ticketId,
            @RequestBody(required = false) PasswordRecoveryAdminActionRequest request,
            Authentication authentication
    ) {
        return ResponseEntity.ok(
                CommonResponse.success(
                        ResponseCode.AUTH_PASSWORD_RECOVERY_REVIEW_STARTED,
                        passwordRecoveryService.startReview(
                                ticketId,
                                authentication.getName(),
                                request != null ? request.getNotes() : null
                        )
                )
        );
    }

    @PostMapping("/auth/admin/password/recovery-requests/{ticketId}/approve")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','SA','ADMIN')")
    public ResponseEntity<CommonResponse<PasswordRecoveryResponse>> approve(
            @PathVariable String ticketId,
            @RequestBody(required = false) PasswordRecoveryAdminActionRequest request,
            Authentication authentication
    ) {
        return ResponseEntity.ok(
                CommonResponse.success(
                        ResponseCode.AUTH_PASSWORD_RECOVERY_APPROVED,
                        passwordRecoveryService.approve(
                                ticketId,
                                authentication.getName(),
                                request != null ? request.getNotes() : null
                        )
                )
        );
    }

    @PostMapping("/auth/admin/password/recovery-requests/{ticketId}/reject")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','SA','ADMIN')")
    public ResponseEntity<CommonResponse<PasswordRecoveryResponse>> reject(
            @PathVariable String ticketId,
            @RequestBody(required = false) PasswordRecoveryAdminActionRequest request,
            Authentication authentication
    ) {
        return ResponseEntity.ok(
                CommonResponse.success(
                        ResponseCode.AUTH_PASSWORD_RECOVERY_REJECTED,
                        passwordRecoveryService.reject(
                                ticketId,
                                authentication.getName(),
                                request != null ? request.getNotes() : null
                        )
                )
        );
    }
}
