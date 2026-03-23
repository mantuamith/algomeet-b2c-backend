package com.algomeet.userservice.controller.admin;

import com.algomeet.userservice.config.BrandingProperties;
import com.algomeet.userservice.dto.ApiResponse;
import com.algomeet.userservice.dto.OrganizationSettings;
import com.algomeet.userservice.exception.LicenseException;
import com.algomeet.userservice.license.LicenseSeatService;
import com.algomeet.userservice.license.licensegaurd.LicenseGuard;
import com.algomeet.userservice.model.TenantBranding;
import com.algomeet.userservice.repository.OrganizationSettingsRepository;
import com.algomeet.userservice.repository.TenantBrandingRepository;
import com.algomeet.userservice.service.BrandingService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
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
    private LicenseGuard licenseGuard;

    @PreAuthorize("hasRole('SUPER_ADMIN')")
    @GetMapping("/status")
    public ApiResponse<Map<String, Object>> status() {

        boolean whiteLabel = licenseService.isWhiteLabelEnabled();
        boolean configured = brandingService.isConfigured();

        Map<String, Object> data = Map.of(
                "whiteLabelEnabled", whiteLabel,
                "logoConfigured", configured,
                "forceSetup", whiteLabel && !configured
        );

        return ApiResponse.success("Branding status", data);
    }



    @PostMapping("/logo")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public ResponseEntity<ApiResponse<String>> uploadLogo(
            @RequestParam MultipartFile file) throws Exception {
        
        licenseGuard.assertLicenseActive();
        

        if (!licenseService.getUsage().isWhiteLabelEnabled()) {
            throw new LicenseException("White-label not enabled");
        }

        // ✅ CALL SERVICE
        String publicUrl = brandingService.saveLogo(file);

        // ✅ Optional: update org table (if you want UI to read from it)
        OrganizationSettings org = orgRepo.findTopByOrderByIdAsc()
                .orElseThrow(() -> new RuntimeException("Org not initialized"));

        org.setLogoUrl(publicUrl);
        orgRepo.save(org);

        return ResponseEntity.ok(
                ApiResponse.success("Logo uploaded successfully", publicUrl)
        );
    }
}