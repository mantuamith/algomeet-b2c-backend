package com.algomeet.userservice.controller.admin;

import com.algomeet.userservice.config.BrandingProperties;
import com.algomeet.userservice.dto.ApiResponse;
import com.algomeet.userservice.dto.BrandingResponse;
import com.algomeet.userservice.dto.BrandingStatusResponse;
import com.algomeet.userservice.dto.OrganizationSettings;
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

    @PostMapping("/logo")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public ResponseEntity<ApiResponse<BrandingResponse>> uploadLogo(
            @RequestParam(value = "file", required = false) MultipartFile file,
            @RequestParam(value = "brandName", required = false) String brandName
    ) throws Exception {

        licenseGuard.assertLicenseActive();

        if (!licenseService.getUsage().isWhiteLabelEnabled()) {
            throw new LicenseException("White-label not enabled");
        }

        OrganizationSettings org = orgRepo.findTopByOrderByIdAsc()
                .orElseThrow(() -> new RuntimeException("Org not initialized"));

        // ✅ Track values to return
        String logoUrl = org.getLogoUrl();
        String finalBrandName = org.getBrandName();

        // ✅ 1. Handle Logo Upload
        if (file != null && !file.isEmpty()) {
            logoUrl = brandingService.saveLogo(file);
            org.setLogoUrl(logoUrl);
        }

        // ✅ 2. Handle Brand Name Update
        if (brandName != null && !brandName.isBlank()) {
            finalBrandName = brandName;
            org.setBrandName(brandName);
        }

        // ✅ Save once
        orgRepo.save(org);

        BrandingResponse response =
                new BrandingResponse(logoUrl, finalBrandName);

        return ResponseEntity.ok(
                ApiResponse.success(ResponseCode.BRANDING_UPLOAD_SUCCESS, response)
        );
    }
}