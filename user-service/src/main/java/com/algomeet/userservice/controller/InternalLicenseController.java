//package com.algomeet.userservice.controller;
//
//import com.algomeet.userservice.license.LicenseRuntimeLoader;
//import com.algomeet.userservice.license.LicenseSeatService;
//import com.algoframe.licensing.offline.model.VerifiedLicense;
//import lombok.RequiredArgsConstructor;
//import org.springframework.http.ResponseEntity;
//import org.springframework.web.bind.annotation.*;
//
//@RestController
//@RequestMapping("/internal/license")
//@RequiredArgsConstructor
//public class InternalLicenseController {
//
//    private final LicenseRuntimeLoader loader;
//    private final LicenseSeatService seatService;
//
//    /**
//     * Called by Auth-Service before issuing tokens.
//     * Blocks login if:
//     *  - License expired
//     *  - Seat limit exceeded
//     */
//    @GetMapping("/validate-login")
//    public ResponseEntity<?> validateLogin(@RequestParam Long userId) {
//
//        VerifiedLicense license = loader.getLicense();
//
//        if (license == null) {
//            return ResponseEntity.status(503)
//                    .body(new LicenseValidationResponse(false, "LICENSE_NOT_LOADED"));
//        }
//
//        if (license.isExpired()) {
//            return ResponseEntity.status(402)
//                    .body(new LicenseValidationResponse(false, "LICENSE_EXPIRED"));
//        }
//
//        try {
//            seatService.assertSeatAvailable();
//        } catch (Exception ex) {
//            return ResponseEntity.status(402)
//                    .body(new LicenseValidationResponse(false, "SEAT_LIMIT_EXCEEDED"));
//        }
//
//        return ResponseEntity.ok(new LicenseValidationResponse(true, "OK"));
//    }
//
//    record LicenseValidationResponse(boolean allowed, String reason) {}
//}
