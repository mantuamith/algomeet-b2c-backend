package com.algomeet.authservice.controller;

import java.util.UUID;

import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.algomeet.authservice.controller.swagger.UserProfileControllerDoc;
import com.algomeet.authservice.dto.CommonResponse;
import com.algomeet.authservice.dto.UserProfileResponse;
import com.algomeet.authservice.dto.UserProfileUpdateRequest;
import com.algomeet.authservice.enums.ResponseCode;
import com.algomeet.authservice.service.UserProfileService;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/auth/user-profiles")
@RequiredArgsConstructor
@SecurityRequirement(name = "bearerAuth")
public class UserProfileController implements UserProfileControllerDoc {

    private final UserProfileService userProfileService;

    // ===============================
    // ✅ GET USER PROFILE
    // ===============================
    @GetMapping("/{id}")
    public ResponseEntity<CommonResponse<UserProfileResponse>> getProfile(@PathVariable UUID id) {

        UserProfileResponse response = userProfileService.findById(id);

        return ResponseEntity.ok(
                CommonResponse.success(ResponseCode.SUCCESS, response)
        );
    }

    // ===============================
    // ✅ UPDATE PROFILE (PUT)
    // ===============================
    @PutMapping("/{id}")
    public ResponseEntity<CommonResponse<UserProfileResponse>> updateProfile(
            @PathVariable UUID id,
            @RequestBody UserProfileUpdateRequest request) {

        UserProfileResponse updated =
                userProfileService.updateProfile(id, request);

        return ResponseEntity.ok(
                CommonResponse.success(ResponseCode.UPDATE_USER_PROFILE_SUCCESS, updated)
        );
    }
}