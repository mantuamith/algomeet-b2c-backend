package com.algomeet.authservice.controller;


import com.algomeet.authservice.client.UserClient;
import com.algomeet.authservice.config.AuthProperties;
import com.algomeet.authservice.controller.swagger.AuthControllerDoc;
import com.algomeet.authservice.dto.*;
import com.algomeet.authservice.enums.DeviceType;
import com.algomeet.authservice.enums.LoginPolicy;
import com.algomeet.authservice.enums.LoginResponseType;
import com.algomeet.authservice.dto.AuthResponse;
import com.algomeet.authservice.dto.RefreshTokenRequest;
import com.algomeet.authservice.dto.UserResponse;

import com.algomeet.authservice.enums.ResponseCode;
import com.algomeet.authservice.service.*;
import com.algomeet.authservice.policy.LoginPolicyEnforcer;
import com.algomeet.authservice.policy.LoginPolicyResolver;
import com.algomeet.authservice.token.RefreshTokenStore;
import com.algomeet.authservice.util.JwtUtil;
import com.algomeet.notificationservice.dto.Notification;
import com.algomeet.notificationservice.enums.NotificationType;
import com.algomeet.notificationservice.service.NotificationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/auth")
@RequiredArgsConstructor
public class AuthController implements AuthControllerDoc{

    private final AuthService authService;
    private final RefreshTokenStore refreshTokenStore;
    private final JwtUtil jwtUtil;
    private final AuthProperties props;
    private final UserLookupService userLookupService;
    private final ForgotPasswordService forgotPasswordService;
    private final QrLoginService qrLoginService;

    private final LoginPolicyResolver loginPolicyResolver;



    private final UserClient userClient;
    private final UserProfileService userProfileService;
    private final SocialAuthService socialAuthService;
    private final NotificationService notificationService;

    // ---------- Helpers (masking, safe logs) ----------
    private String mLogin(String v){
        return v == null ? "null" : v.replaceAll("^(.{2}).+(@.*)?$","$1***$2");
    }
    private String mDev(String v)
    {
        return v == null ? "null" : (v.length()<=6? "***" : v.substring(0,3)+"***"+v.substring(v.length()-3)); }


    // ----------------- Token Refresh ------------------
    @PostMapping("/refresh")
    public ResponseEntity<AuthResponse> refresh(
            @RequestBody RefreshTokenRequest request
    ) {
        // DO NOT LOG refresh token
        log.info("REFRESH: attempt");

        try {
            AuthResponse response =
                    authService.refreshAccessToken(request.getRefreshToken());

            if (ResponseCode.AUTH_INVALID_REFRESH_TOKEN.getCode()
                    .equals(response.getCode())) {

                log.warn("REFRESH: invalid refresh token");

                return ResponseEntity
                        .status(HttpStatus.UNAUTHORIZED)
                        .body(response); // ✅ unchanged
            }

            log.info("REFRESH: success for userId={}",
                    response.getUser() != null ? response.getUser().getId() : "unknown");

            return ResponseEntity.ok(response); // ✅ unchanged

        } catch (Exception e) {

            log.error("REFRESH: failed error={}", e.toString(), e);

            return ResponseEntity
                    .status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(AuthResponse.failure(
                            ResponseCode.AUTH_REFRESH_FAILED.getCode(),
                            ResponseCode.AUTH_REFRESH_FAILED.getMessage(),
                            HttpStatus.INTERNAL_SERVER_ERROR.value()
                    ));
        }
    }

    @PostMapping("/change-password")
    public ResponseEntity<AuthResponse> changePassword(
            Authentication authentication,
            @Valid @RequestBody ChangePasswordRequest request
    ) {
        authService.changePassword(authentication.getName(), request);

        return ResponseEntity.ok(
                AuthResponse.success(
                        ResponseCode.AUTH_PASSWORD_CHANGE_SUCCESS,
                        null
                )
        );
    }

    @PostMapping("/password/forgot/init")
    public ResponseEntity<CommonResponse<ForgotPasswordInitResponse>> forgotPasswordInit(
            @Valid @RequestBody ForgotPasswordInitRequest request
    ) {
        ForgotPasswordInitResponse response = forgotPasswordService.init(request);
        return ResponseEntity.ok(
                CommonResponse.success(ResponseCode.AUTH_FORGOT_INIT_SUCCESS, response)
        );
    }

    @PostMapping("/password/forgot/verify")
    public ResponseEntity<CommonResponse<ForgotPasswordVerifyResponse>> forgotPasswordVerify(
            @Valid @RequestBody ForgotPasswordVerifyRequest request
    ) {
        ForgotPasswordVerifyResponse response = forgotPasswordService.verify(request);
        return ResponseEntity.ok(
                CommonResponse.success(ResponseCode.AUTH_FORGOT_VERIFY_SUCCESS, response)
        );
    }

    @PostMapping("/password/forgot/reset")
    public ResponseEntity<AuthResponse> forgotPasswordReset(
            @Valid @RequestBody ForgotPasswordResetRequest request
    ) {
        forgotPasswordService.reset(request);
        return ResponseEntity.ok(
                AuthResponse.success(
                        ResponseCode.AUTH_PASSWORD_RESET_SUCCESS,
                        null
                )
        );
    }


    // ----------------- Delete Account -----------------
    @DeleteMapping("/delete")
    public ResponseEntity<AuthResponse> deleteAccount(
            @RequestHeader("Authorization") String authHeader
    ) {
        // DO NOT LOG tokens
        log.info("DELETE: attempt");

        try {
            String token = authHeader.replace("Bearer ", "");
            authService.deleteUser(token);

            log.info("DELETE: success");

            return ResponseEntity.ok(
                    AuthResponse.success(
                            ResponseCode.AUTH_USER_DELETED,
                            null
                    )
            );

        } catch (Exception e) {

            log.error("DELETE: failed error={}", e.toString(), e);

            return ResponseEntity
                    .status(HttpStatus.BAD_REQUEST)
                    .body(AuthResponse.failure(
                            ResponseCode.AUTH_DELETE_FAILED.getCode(),
                            ResponseCode.AUTH_DELETE_FAILED.getMessage(),
                            HttpStatus.BAD_REQUEST.value()
                    ));
        }
    }

    // ----------------- Logout -------------------------
    @PostMapping("/logout")
    public ResponseEntity<AuthResponse> logout(
            @RequestBody(required = false) RefreshTokenRequest request,
            @RequestHeader("Authorization") String authHeader,
            @RequestHeader(value = "X-Device-Id", required = false) String deviceId) {

        log.info("LOGOUT: attempt");

        final String refreshToken = (request == null) ? null : request.getRefreshToken();

        try {
            // 1) Extract and validate access token
            if (authHeader == null || !authHeader.startsWith("Bearer ")) {
                return ResponseEntity
                        .status(HttpStatus.UNAUTHORIZED)
                        .body(AuthResponse.failure(
                                ResponseCode.AUTH_LOGOUT_FAILED.getCode(),
                                "Missing or invalid Authorization header",
                                HttpStatus.UNAUTHORIZED.value()
                        ));
            }

            final String accessToken = authHeader.substring(7);

            if (!jwtUtil.isTokenValid(accessToken)) {
                return ResponseEntity
                        .status(HttpStatus.UNAUTHORIZED)
                        .body(AuthResponse.failure(
                                ResponseCode.AUTH_LOGOUT_FAILED.getCode(),
                                "Invalid access token",
                                HttpStatus.UNAUTHORIZED.value()
                        ));
            }

            // 2) Pull identity + sid from token
            final String email = jwtUtil.extractEmail(accessToken);
            final String sidFromToken = jwtUtil.extractSid(accessToken);

            // 3) Validate refresh token ownership
            if (refreshToken != null && !refreshToken.isBlank()) {
                String owner = refreshTokenStore.getEmailForToken(refreshToken);

                if (owner == null || !owner.equals(email)) {
                    log.warn("LOGOUT: refresh token mismatch storedEmail={} tokenEmail={}",
                            mLogin(owner), mLogin(email));

                    return ResponseEntity
                            .status(HttpStatus.FORBIDDEN)
                            .body(AuthResponse.failure(
                                    ResponseCode.AUTH_LOGOUT_FAILED.getCode(),
                                    "Refresh token does not belong to the authenticated user",
                                    HttpStatus.FORBIDDEN.value()
                            ));
                }

                refreshTokenStore.remove(refreshToken);
            }

            // 4) Rotate session (invalidate access token)
            UserResponse user = userLookupService.findByLoginOr404(email);

            String effectiveDeviceId = (deviceId != null && !deviceId.isBlank())
                    ? deviceId
                    : user.getActiveDeviceId();

            if (effectiveDeviceId != null) {
                String newSid = java.util.UUID.randomUUID().toString();

                try {
                    userClient.startSession(user.getId(), effectiveDeviceId, newSid);
                } catch (Exception e) {
                    log.warn("LOGOUT: session rotation failed for userId={} deviceId={} err={}",
                            user.getId(), effectiveDeviceId, e.toString());
                }
            }

            log.info("LOGOUT: success email={}", mLogin(email));

            return ResponseEntity.ok(
                    AuthResponse.success(
                            ResponseCode.AUTH_LOGOUT_SUCCESS,
                            null
                    )
            );

        } catch (Exception e) {

            log.error("LOGOUT: failed error={}", e.toString());

            return ResponseEntity
                    .status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(AuthResponse.failure(
                            ResponseCode.AUTH_LOGOUT_FAILED.getCode(),
                            ResponseCode.AUTH_LOGOUT_FAILED.getMessage(),
                            HttpStatus.INTERNAL_SERVER_ERROR.value()
                    ));
        }
    }


    // ----------------- New Flow: INIT -----------------
    @Operation(
            summary = "Create QR login session",
            description = "Creates a short-lived QR pairing session for the web app. The returned qrPayload should be rendered as a QR code and polled until it is approved from a logged-in mobile device.",
            responses = {
                    @ApiResponse(responseCode = "200", description = "QR session created",
                            content = @Content(schema = @Schema(implementation = CommonResponse.class)))
            }
    )
    @PostMapping("/qr/sessions")
    public ResponseEntity<CommonResponse<QrLoginSessionResponse>> createQrSession(
            @Valid @RequestBody QrLoginSessionRequest request
    ) {
        return ResponseEntity.ok(
                CommonResponse.success(
                        ResponseCode.AUTH_QR_LOGIN_STARTED,
                        qrLoginService.createSession(request)
                )
        );
    }

    @Operation(
            summary = "Get QR login session status",
            description = "Used by the web client to poll the QR pairing state. When approved, the response includes the access and refresh tokens once.",
            responses = {
                    @ApiResponse(responseCode = "200", description = "QR session status returned",
                            content = @Content(schema = @Schema(implementation = CommonResponse.class))),
                    @ApiResponse(responseCode = "404", description = "QR session not found")
            }
    )
    @GetMapping("/qr/sessions/{pairingCode}")
    public ResponseEntity<CommonResponse<QrLoginSessionResponse>> getQrSessionStatus(
            @PathVariable String pairingCode
    ) {
        QrLoginSessionResponse response = qrLoginService.getStatus(pairingCode);
        return ResponseEntity.ok(CommonResponse.success(qrResponseCode(response), response));
    }

    @Operation(
            summary = "Approve or reject a QR login session",
            description = "Called by an authenticated mobile device after scanning the QR code from the web app.",
            responses = {
                    @ApiResponse(responseCode = "200", description = "QR session resolved",
                            content = @Content(schema = @Schema(implementation = CommonResponse.class))),
                    @ApiResponse(responseCode = "401", description = "Approving device is not authenticated")
            }
    )
    @PostMapping("/qr/sessions/{pairingCode}/approval")
    public ResponseEntity<CommonResponse<QrLoginSessionResponse>> resolveQrSession(
            Authentication authentication,
            @PathVariable String pairingCode,
            @RequestBody(required = false) QrLoginApprovalRequest request
    ) {
        boolean approve = request == null || !Boolean.FALSE.equals(request.getApprove());
        QrLoginSessionResponse response = qrLoginService.resolveSession(
                pairingCode,
                authentication.getName(),
                approve
        );
        return ResponseEntity.ok(CommonResponse.success(qrResponseCode(response), response));
    }

    // ----------------- Self-Registration ---------------
    @PostMapping("/register")
    public ResponseEntity<AuthResponse> register(
            @Valid @RequestBody RegisterRequest request
    ) {
        log.info("REGISTER: attempt email={} deviceType={}", mLogin(request.getEmail()), request.getDeviceType());

        AuthResponse response = authService.register(request);

        log.info("REGISTER: success email={}", mLogin(request.getEmail()));

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    // ----------------- Social Sign-In -------------------
    @PostMapping("/social/google")
    public ResponseEntity<AuthResponse> signInWithGoogle(
            @Valid @RequestBody GoogleSignInRequest request
    ) {
        log.info("GOOGLE_SIGN_IN: attempt deviceType={}", request.getDeviceType());

        AuthResponse response = socialAuthService.signInWithGoogle(request);

        log.info("GOOGLE_SIGN_IN: success email={}",
                response.getUser() != null ? mLogin(response.getUser().getEmail()) : "unknown");

        return ResponseEntity.ok(response);
    }

    @PostMapping("/social/apple")
    public ResponseEntity<AuthResponse> signInWithApple(
            @Valid @RequestBody AppleSignInRequest request
    ) {
        log.info("APPLE_SIGN_IN: attempt deviceType={}", request.getDeviceType());

        AuthResponse response = socialAuthService.signInWithApple(request);

        log.info("APPLE_SIGN_IN: success email={}",
                response.getUser() != null ? mLogin(response.getUser().getEmail()) : "unknown");

        return ResponseEntity.ok(response);
    }

    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(
            @Valid @RequestBody LoginRequest request
    ) {
        log.info("LOGIN:init attempt login={} deviceId={} deviceType={}",
                mLogin(request.getLogin()), mDev(request.getDeviceId()), request.getDeviceType());

        final boolean override = Boolean.TRUE.equals(request.getOverrideExisting());

        // 1) Lookup user
        UserResponse user = userLookupService.findByLoginOr404(request.getLogin());

        // 2) Resolve policy
        LoginPolicy policy = loginPolicyResolver.resolve(user);

        // 3) Enforce high-level policy constraints
        try {
            LoginPolicyEnforcer.enforce(policy, request.getDeviceType());
        } catch (Exception ex) {
            log.warn("LOGIN:init policy blocked login={} policy={} deviceType={} reason={}",
                    mLogin(request.getLogin()), policy, request.getDeviceType(), ex.getMessage());
            throw ex;
        }

        AuthResponse auth = authService.validatePassword(
                request.getLogin(),
                request.getPassword()
        );

        // 🔴 INVALID CREDENTIALS
        if (auth == null ||
                !ResponseCode.AUTH_LOGIN_SUCCESS.getCode().equals(auth.getCode())) {

            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid credentials");
        }

        // 4) Single-device lock
        try {
            if (props.getAuth().isSingleActiveDevice()
                    && user.getActiveDeviceId() != null
                    && !user.getActiveDeviceId().equals(request.getDeviceId())
                    && !override) {

                notifyDeviceLocked(user, request.getDeviceType());

                return ResponseEntity.status(423).body(
                        AuthResponse.failure(
                                "AUTH_DEVICE_LOCKED",
                                "This account is active on another device.",
                                423
                        )
                );
            }
        } catch (Exception ex) {
            log.warn("LOGIN:init single-device blocked login={} activeDeviceId={} incomingDeviceId={} reason={}",
                    mLogin(request.getLogin()), mDev(user.getActiveDeviceId()), mDev(request.getDeviceId()), ex.getMessage());
            throw ex;
        }

        // 5) Policy handling
        switch (policy) {

            case DIRECT: {

                AuthResponse finalTokens =
                        authService.issueTokensFor(user, request.getDeviceId(), override);

                // Update FCM push token for the device that just logged in
                if (StringUtils.hasLength(request.getDeviceToken())) {
                    try {
                        userClient.updateDeviceTypeAndToken(
                                user.getId(), request.getDeviceType().name(), request.getDeviceToken());
                    } catch (Exception ex) {
                        log.warn("LOGIN: failed to update device token userId={} reason={}",
                                user.getId(), ex.getMessage());
                    }
                }
                // if (StringUtils.hasLength(request.getLang())) {
                // Update to user preferred language
                // UserProfileUpdateRequest userProfileUpdateRequest = new UserProfileUpdateRequest();
                // userProfileUpdateRequest.setLang(request.getLang());
                // userProfileService.updateProfile(user.getUserKey(), userProfileUpdateRequest);
                // }

                String refId = (user.getUserKey() != null)
                        ? user.getUserKey().toString()
                        : String.valueOf(user.getUsername());

                return ResponseEntity.ok(finalTokens);
            }

            default:
                throw new IllegalArgumentException("Unsupported login policy: " + policy);
        }
    }

    private String mask(String s){ return s==null?"":(s.length()<=2?s:"**"+s.substring(Math.max(0,s.length()-2))); }
    private String maskEmail(String e){ return e==null?"":e.replaceAll("(^.).*(@.*$)","$1***$2"); }
    private String maskPhone(String p){ return p==null?"":p.replaceAll(".(?=.{2})","*"); }

    private ResponseCode qrResponseCode(QrLoginSessionResponse response) {
        return switch (response.getStatus()) {
            case APPROVED -> ResponseCode.AUTH_QR_LOGIN_APPROVED;
            case REJECTED -> ResponseCode.AUTH_QR_LOGIN_REJECTED;
            case EXPIRED -> ResponseCode.AUTH_QR_LOGIN_EXPIRED;
            case PENDING -> ResponseCode.AUTH_QR_LOGIN_PENDING;
        };
    }

    /**
     * Lets the account owner know a login attempt from another device was
     * blocked by the single-active-device policy, since it's silent to them
     * otherwise -- a real account-security signal (someone tried to log in),
     * not just a UX message shown to the blocked attempt.
     */
    private void notifyDeviceLocked(UserResponse user, DeviceType attemptedDeviceType) {
        try {
            Notification notif = Notification.builder()
                    .receiverIds(java.util.Set.of(user.getUsername()))
                    .type(NotificationType.LOCKED_SINGLE_DEVICE)
                    .title("Login attempt blocked")
                    .body("Someone tried to sign in to your account from another device"
                            + (attemptedDeviceType != null ? " (" + attemptedDeviceType + ")" : "") + ".")
                    .tenantId(user.getTenantId())
                    .deliveryAckRequired(true)
                    .build();
            notificationService.sendPush(notif);
        } catch (Exception ex) {
            log.warn("LOGIN: failed to publish LOCKED_SINGLE_DEVICE notification userId={} reason={}",
                    user.getId(), ex.getMessage());
        }
    }
}
