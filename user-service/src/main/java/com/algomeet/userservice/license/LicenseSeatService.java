//package com.algomeet.userservice.license;
//
//import com.algoframe.licensing.offline.model.VerifiedLicense;
//import com.algomeet.userservice.dto.LicenseUsageResponse;
//import com.algomeet.userservice.repository.UserRepository;
//import lombok.RequiredArgsConstructor;
//import org.springframework.stereotype.Service;
//
//import java.util.Set;
//
//@Service
//@RequiredArgsConstructor
//public class LicenseSeatService {
//
//    private final LicenseRuntimeLoader loader;
//    private final UserRepository userRepository;
//
//
//    public void assertSeatsAvailableForBulk(long requestedSeats) {
//
//        VerifiedLicense license = loader.getLicense();
//
//        if (license == null) {
//            throw new IllegalStateException("License not loaded");
//        }
//
//        int licensedSeats = extractUserLimit(license.getFeatures());
//        long usedSeats = userRepository.count();
//
//        long remaining = licensedSeats - usedSeats;
//
//        if (requestedSeats > remaining) {
//            throw new IllegalStateException(
//                    "Insufficient licensed seats. Requested=" + requestedSeats +
//                            ", Available=" + remaining +
//                            ", Licensed=" + licensedSeats +
//                            ", Used=" + usedSeats
//            );
//        }
//    }
//
//
//    public void assertSeatAvailable() {
//
//        VerifiedLicense license = loader.getLicense();
//
//        if (license == null) {
//            throw new IllegalStateException("License not loaded");
//        }
//
//        int licensedSeats = extractUserLimit(license.getFeatures());
//
//        long usedSeats = userRepository.count();
//
//        if (usedSeats >= licensedSeats) {
//            throw new IllegalStateException(
//                    "Seat limit exceeded. Licensed=" + licensedSeats +
//                            ", Used=" + usedSeats
//            );
//        }
//    }
//
//    /**
//     * Reads USER_LIMIT_X feature from license.
//     * Example feature: USER_LIMIT_500
//     */
//    private int extractUserLimit(Set<String> features) {
//
//        if (features == null || features.isEmpty()) {
//            throw new IllegalStateException("License has no features defined");
//        }
//
//        return features.stream()
//                .filter(f -> f.startsWith("USER_LIMIT_"))
//                .findFirst()
//                .map(f -> f.substring("USER_LIMIT_".length()))
//                .map(Integer::parseInt)
//                .orElseThrow(() ->
//                        new IllegalStateException("USER_LIMIT feature missing in license")
//                );
//    }
//
//    public LicenseUsageResponse getUsage() {
//
//        VerifiedLicense license = loader.getLicense();
//
//        if (license == null) {
//            throw new IllegalStateException("License not loaded");
//        }
//
//        int licensedSeats = extractUserLimit(license.getFeatures());
//        long usedSeats = userRepository.count();
//
//        return LicenseUsageResponse.builder()
//                .product(license.getProduct())
//                .plan(license.getPlan())
//                .licensedSeats(licensedSeats)
//                .usedSeats(usedSeats)
//                .availableSeats(Math.max(licensedSeats - usedSeats, 0))
//                .expiresAt(license.getExpiresAt())
//                .expired(license.isExpired())
//                .build();
//    }
//
//}
