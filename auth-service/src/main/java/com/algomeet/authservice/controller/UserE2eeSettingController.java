package com.algomeet.authservice.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import com.algomeet.authservice.controller.swagger.UserE2eeSettingControllerDoc;
import com.algomeet.authservice.dto.CommonResponse;
import com.algomeet.authservice.dto.UserE2eeSettingRequest;
import com.algomeet.authservice.dto.UserE2eeSettingResponse;
import com.algomeet.authservice.enums.ResponseCode;
import com.algomeet.authservice.service.UserE2eeSettingService;
import com.algomeet.authservice.util.SecurityUtil;

import io.swagger.v3.oas.annotations.security.SecurityRequirement;

/**
 * REST controller for managing End-to-End Encryption (E2EE) user settings.
 */
@RestController
@RequestMapping("/auth/user-e2ee-settings")
@SecurityRequirement(name = "bearerAuth")
public class UserE2eeSettingController implements UserE2eeSettingControllerDoc {

    private final UserE2eeSettingService service;

    public UserE2eeSettingController(UserE2eeSettingService service) {
        this.service = service;
    }

    // ===============================
    // ✅ GET USER SETTINGS
    // ===============================
    @Override
    @GetMapping
    public ResponseEntity<CommonResponse<UserE2eeSettingResponse>> getById() {

        UserE2eeSettingResponse response =
                service.getUserSettingById(SecurityUtil.getUserKey());

        return ResponseEntity.ok(
                CommonResponse.success(ResponseCode.SUCCESS, response)
        );
    }

    // ===============================
    // ✅ CREATE OR UPDATE
    // ===============================
    @Override
    @PostMapping
    public ResponseEntity<CommonResponse<UserE2eeSettingResponse>> createOrUpdate(
            @Validated @RequestBody UserE2eeSettingRequest request) {

        UserE2eeSettingResponse updated =
                service.createOrUpdateUserSetting(SecurityUtil.getUserKey(), request);

        return ResponseEntity.ok(
                CommonResponse.success(ResponseCode.SUCCESS, updated)
        );
    }
}