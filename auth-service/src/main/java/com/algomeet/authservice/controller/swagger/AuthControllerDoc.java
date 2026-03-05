package com.algomeet.authservice.controller.swagger;

import com.algomeet.authservice.dto.LoginRequest;
import org.springframework.http.ResponseEntity;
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