package com.algomeet.userservice.controller.openapi;

import com.algomeet.userservice.enums.ResponseCode;
import org.springframework.web.bind.annotation.RestController;



import com.algomeet.userservice.dto.ApiResponse;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/public/app")
@RequiredArgsConstructor
public class PublicAppController {

    /**
     * Public bootstrap API
     * Used by frontend to load initial app configuration
     */
    @GetMapping("/bootstrap")
    public ResponseEntity<ApiResponse<Void>> bootstrap() {
        return ResponseEntity.ok(
                ApiResponse.success(ResponseCode.APP_BOOTSTRAP_SUCCESS, null)
        );
    }
}