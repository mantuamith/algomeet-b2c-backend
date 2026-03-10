//package com.algomeet.userservice.controller.admin;
//
//import com.algomeet.userservice.license.LicenseRuntimeLoader;
//import com.algomeet.userservice.license.LicenseSeatService;
//import com.algomeet.userservice.dto.LicenseUsageResponse;
//import lombok.RequiredArgsConstructor;
//import org.springframework.security.access.prepost.PreAuthorize;
//import org.springframework.web.bind.annotation.*;
//
//@RestController
//@RequestMapping("/api/admin/license")
//@RequiredArgsConstructor
//public class LicenseAdminController {
//
//    private final LicenseSeatService licenseSeatService;
//    private final LicenseRuntimeLoader licenseRuntimeLoader;
//
//    @PreAuthorize("hasAnyRole('SUPER_ADMIN','ADMIN')")
//    @GetMapping("/usage")
//    public LicenseUsageResponse usage() {
//        return licenseSeatService.getUsage();
//    }
//
//    @PreAuthorize("hasRole('SUPER_ADMIN')")
//    @PostMapping("/reload")
//    public String reload() {
//        licenseRuntimeLoader.reload();
//        return "License reloaded successfully";
//    }
//}
