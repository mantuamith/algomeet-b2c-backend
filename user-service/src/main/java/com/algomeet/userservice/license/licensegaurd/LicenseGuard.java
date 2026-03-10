//package com.algomeet.userservice.license.licensegaurd;
//
//import com.algoframe.licensing.offline.model.VerifiedLicense;
////import com.algomeet.userservice.license.LicenseRuntimeLoader;
//import lombok.RequiredArgsConstructor;
//import org.springframework.stereotype.Service;
//
//@Service
//@RequiredArgsConstructor
//public class LicenseGuard {
//
//    private final LicenseRuntimeLoader loader;
//
//    /**
//     * Ensures license exists and is not expired.
//     * Call this before any licensed operation.
//     */
//    public void assertLicenseActive() {
//
//        VerifiedLicense license = loader.getLicense();
//
//        if (license == null) {
//            throw new IllegalStateException("License not loaded");
//        }
//
//        if (license.isExpired()) {
//            throw new IllegalStateException(
//                    "License expired on " + license.getExpiresAt()
//            );
//        }
//    }
//}
