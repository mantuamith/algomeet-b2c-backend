package com.algomeet.authservice.controller.swagger;

import com.algomeet.authservice.dto.ChangePasswordRequest;
import com.algomeet.authservice.dto.CommonResponse;
import com.algomeet.authservice.dto.ForgotPasswordInitResponse;
import com.algomeet.authservice.dto.ForgotPasswordInitRequest;
import com.algomeet.authservice.dto.ForgotPasswordResetRequest;
import com.algomeet.authservice.dto.ForgotPasswordVerifyRequest;
import com.algomeet.authservice.dto.ForgotPasswordVerifyResponse;
import com.algomeet.authservice.dto.LoginRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;

import com.algomeet.authservice.dto.AuthResponse;
import com.algomeet.authservice.dto.RefreshTokenRequest;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

@Tag(name = "Authentication", description = "Endpoints for authentication, registration, and password management")
public interface AuthControllerDoc {

    // ================== TOKEN REFRESH ==================
    @Operation(
        summary = "Refresh access token",
        description = "Refreshes an access token using a valid refresh token.",
        responses = {
            @ApiResponse(responseCode = "200", description = "Token refreshed successfully",
                content = @Content(schema = @Schema(implementation = AuthResponse.class))),
            @ApiResponse(responseCode = "401", description = "Invalid refresh token"),
            @ApiResponse(responseCode = "500", description = "Server error")
        }
    )
    public ResponseEntity<?> refresh(@RequestBody RefreshTokenRequest request);

    @Operation(
        summary = "Change password",
        description = "Changes the password for the currently authenticated user after verifying the current password.",
        responses = {
            @ApiResponse(responseCode = "200", description = "Password changed successfully",
                content = @Content(schema = @Schema(implementation = AuthResponse.class))),
            @ApiResponse(responseCode = "401", description = "Current password is incorrect"),
            @ApiResponse(responseCode = "400", description = "Invalid request")
        }
    )
    public ResponseEntity<?> changePassword(Authentication authentication,
                                            @Valid @RequestBody ChangePasswordRequest request);

    @Operation(
        summary = "Initialize forgot password",
        description = "Starts the forgot password flow and returns the configured security questions for the account.",
        responses = {
            @ApiResponse(responseCode = "200", description = "Security questions returned",
                content = @Content(schema = @Schema(implementation = CommonResponse.class)))
        }
    )
    public ResponseEntity<?> forgotPasswordInit(@Valid @RequestBody ForgotPasswordInitRequest request);

    @Operation(
        summary = "Verify forgot password security question",
        description = "Verifies the selected security question answer and returns a reset ticket.",
        responses = {
            @ApiResponse(responseCode = "200", description = "Security question verified",
                content = @Content(schema = @Schema(implementation = CommonResponse.class))),
            @ApiResponse(responseCode = "400", description = "Invalid security question answer")
        }
    )
    public ResponseEntity<?> forgotPasswordVerify(@Valid @RequestBody ForgotPasswordVerifyRequest request);

    @Operation(
        summary = "Reset password using ticket",
        description = "Resets the password using a valid forgot-password reset ticket.",
        responses = {
            @ApiResponse(responseCode = "200", description = "Password reset successful"),
            @ApiResponse(responseCode = "400", description = "Invalid or expired reset ticket")
        }
    )
    public ResponseEntity<?> forgotPasswordReset(@Valid @RequestBody ForgotPasswordResetRequest request);

    // ================== DELETE ACCOUNT =================
    @Operation(
        summary = "Delete account",
        description = "Deletes the currently authenticated user account.",
        responses = {
            @ApiResponse(responseCode = "200", description = "User deleted successfully"),
            @ApiResponse(responseCode = "400", description = "Failed to delete user")
        }
    )
    public ResponseEntity<?> deleteAccount(
        @Parameter(description = "Authorization header with Bearer token") 
        @RequestHeader("Authorization") String authHeader);

    // ================== LOGOUT =========================
    @Operation(
        summary = "Logout",
        description = "Logs out the user, revokes refresh token, and rotates session if needed.",
        responses = {
            @ApiResponse(responseCode = "200", description = "Logout successful"),
            @ApiResponse(responseCode = "401", description = "Invalid or missing Authorization header"),
            @ApiResponse(responseCode = "500", description = "Server error")
        }
    )
    public ResponseEntity<?> logout(
        @RequestBody(required = false) RefreshTokenRequest request,
        @Parameter(description = "Authorization header with Bearer token") 
        @RequestHeader("Authorization") String authHeader,
        @Parameter(description = "Optional device ID") 
        @RequestHeader(value = "X-Device-Id", required = false) String deviceId);

    // ================== LOGIN=====================
    @Operation(
        summary = "Initialize login",
        description = "Starts the login process. Depending on policy, may return tokens directly or require OTP verification.",
        responses = {
            @ApiResponse(responseCode = "200", description = "Login initialized",
                content = @Content(schema = @Schema(implementation = AuthResponse.class))),
            @ApiResponse(responseCode = "401", description = "Invalid credentials"),
            @ApiResponse(responseCode = "423", description = "Device lock active")
        }
    )
    public ResponseEntity<?> login(@Valid @RequestBody LoginRequest request);

}
