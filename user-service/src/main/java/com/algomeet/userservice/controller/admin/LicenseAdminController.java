package com.algomeet.userservice.controller.admin;

import com.algomeet.userservice.dto.ApiResponse;
import com.algomeet.userservice.license.LicenseRuntimeLoader;
import com.algomeet.userservice.license.LicenseSeatService;
import com.algomeet.userservice.dto.LicenseUsageResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin/license")
@RequiredArgsConstructor
public class LicenseAdminController {

    private final LicenseSeatService licenseSeatService;
    private final LicenseRuntimeLoader licenseRuntimeLoader;

    @PreAuthorize("hasAnyRole('SUPER_ADMIN','ADMIN')")
    @GetMapping("/usage")
    public ResponseEntity<ApiResponse<LicenseUsageResponse>> usage() {

        LicenseUsageResponse usage = licenseSeatService.getUsage();

        return ResponseEntity.ok(
                ApiResponse.<LicenseUsageResponse>builder()
                        .success(true)
                        .message("License usage fetched successfully")
                        .data(usage)
                        .status(200)
                        .timestamp(java.time.Instant.now())
                        .build()
        );
    }

    @PreAuthorize("hasRole('SUPER_ADMIN')")
    @PostMapping("/reload")
    public ResponseEntity<ApiResponse<Void>> reload() {

        licenseRuntimeLoader.reload();

        return ResponseEntity.ok(
                ApiResponse.<Void>builder()
                        .success(true)
                        .message("License reloaded successfully")
                        .data(null)
                        .status(200)
                        .timestamp(java.time.Instant.now())
                        .build()
        );
    }
}
