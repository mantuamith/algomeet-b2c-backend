package com.algomeet.userservice.controller.admin;

import com.algomeet.userservice.config.BrandingProperties;
import com.algomeet.userservice.dto.*;
import com.algomeet.userservice.enums.ResponseCode;
import com.algomeet.userservice.exception.LicenseException;
import com.algomeet.userservice.license.LicenseSeatService;
import com.algomeet.userservice.license.licensegaurd.LicenseGuard;
import com.algomeet.userservice.repository.OrganizationSettingsRepository;
import com.algomeet.userservice.repository.TenantBrandingRepository;
import com.algomeet.userservice.service.BrandingService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/admin/branding")
@RequiredArgsConstructor
public class BrandingAdminController {

    private final BrandingService brandingService;
    private final LicenseSeatService licenseService;
    private final OrganizationSettingsRepository orgRepo;
    private final BrandingProperties brandingProperties;
    private final TenantBrandingRepository repository;
    private final LicenseGuard licenseGuard;

    @PreAuthorize("hasRole('SUPER_ADMIN')")
    @GetMapping("/status")
    public ApiResponse<BrandingStatusResponse> status() {

        boolean whiteLabel = licenseService.isWhiteLabelEnabled();
        boolean configured = brandingService.isConfigured();

        BrandingStatusResponse data = new BrandingStatusResponse(
                whiteLabel,
                configured,
                whiteLabel && !configured
        );

        return ApiResponse.success(ResponseCode.SUCCESS, data);
    }

    @PostMapping("/branding")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public ResponseEntity<ApiResponse<BrandingResponse>> updateBranding(
            @RequestPart(value = "file", required = false) MultipartFile file,
            @RequestPart(value = "data", required = false) BrandingUpdateRequest request
    ) throws Exception {

        licenseGuard.assertLicenseActive();

        if (!licenseService.getUsage().isWhiteLabelEnabled()) {
            throw new LicenseException("White-label not enabled");
        }

        OrganizationSettings org = orgRepo.findTopByOrderByIdAsc()
                .orElseThrow(() -> new RuntimeException("Org not initialized"));

        // ===============================
        // CURRENT VALUES
        // ===============================
        String logoUrl = org.getLogoUrl();
        String brandName = org.getBrandName();

        // ===============================
        // 1. LOGO UPDATE
        // ===============================
        if (file != null && !file.isEmpty()) {
            logoUrl = brandingService.saveLogo(file);
            org.setLogoUrl(logoUrl);
        }

        // ===============================
        // 2. FIELD UPDATES (SAFE PARTIAL UPDATE)
        // ===============================
        if (request != null) {

            if (request.brandName() != null && !request.brandName().isBlank()) {
                brandName = request.brandName();
                org.setBrandName(brandName);
            }

            if (request.domain() != null && !request.domain().isBlank()) {
                org.setDomain(request.domain());
            }

            if (request.supportEmail() != null && !request.supportEmail().isBlank()) {
                org.setSupportEmail(request.supportEmail());
            }

            if (request.supportPhone() != null && !request.supportPhone().isBlank()) {
                org.setSupportPhone(request.supportPhone());
            }
        }

        // ===============================
        // SAVE ONCE
        // ===============================
        orgRepo.save(org);

        BrandingResponse response =
                new BrandingResponse(logoUrl, brandName);

        return ResponseEntity.ok(
                ApiResponse.success(ResponseCode.BRANDING_UPLOAD_SUCCESS, response)
        );
    }
}