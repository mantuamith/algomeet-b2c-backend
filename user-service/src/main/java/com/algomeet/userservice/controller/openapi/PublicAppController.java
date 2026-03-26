package com.algomeet.userservice.controller.openapi;

import com.algomeet.userservice.enums.ResponseCode;
import org.springframework.web.bind.annotation.RestController;



import com.algomeet.userservice.dto.ApiResponse;
import com.algomeet.userservice.dto.LicenseUsageResponse;
import com.algomeet.userservice.license.LicenseSeatService;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/public/app")
@RequiredArgsConstructor
public class PublicAppController {

    private final LicenseSeatService licenseSeatService;

    /**
     * Public bootstrap API
     * Used by frontend to load initial app configuration like license usage
     */
    @GetMapping("/bootstrap")
    public ResponseEntity<ApiResponse<LicenseUsageResponse>> bootstrap() {
        return ResponseEntity.ok(
                ApiResponse.success(ResponseCode.APP_BOOTSTRAP_SUCCESS, licenseSeatService.getUsage())
        );
    }
}