package com.algomeet.userservice.license;

import com.algoframe.licensing.offline.model.VerifiedLicense;
import com.algomeet.userservice.dto.OrganizationSettings;
import com.algomeet.userservice.exception.LicenseException;
import com.algomeet.userservice.dto.LicenseUsageResponse;
import com.algomeet.userservice.repository.OrganizationSettingsRepository;
import com.algomeet.userservice.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.Set;

@Service
@RequiredArgsConstructor
@Slf4j
public class LicenseSeatService {

    private static final String EXCLUDED_SEAT_ROLE = "SUPER_ADMIN";

    private final LicenseRuntimeLoader loader;
    private final UserRepository userRepository;
    private final OrganizationSettingsRepository orgRepo;

    public void assertSeatsAvailableForBulk(long requestedSeats) {

        VerifiedLicense license = loader.getLicense();

        int licensedSeats = loader.extractUserLimit(license.getFeatures());
        long usedSeats = countBillableSeats();

        long remaining = licensedSeats - usedSeats;

        if (requestedSeats > remaining) {
            throw new LicenseException(
                    "Insufficient licensed seats. Requested=" + requestedSeats +
                            ", Available=" + remaining
            );
        }
    }

    public void assertSeatAvailable() {

        VerifiedLicense license = loader.getLicense();

        int licensedSeats = loader.extractUserLimit(license.getFeatures());
        long usedSeats = countBillableSeats();

        if (usedSeats >= licensedSeats) {
            throw new LicenseException(
                    "Seat limit exceeded. Licensed=" + licensedSeats +
                            ", Used=" + usedSeats
            );
        }
    }

    public boolean isWhiteLabelEnabled() {
        VerifiedLicense license = loader.getLicense();
        return license != null &&
                license.getFeatures() != null &&
                license.getFeatures().contains("WHITE_LABEL");
    }

    public LicenseUsageResponse getUsage() {

        VerifiedLicense license = loader.getLicense();

        int licensedSeats = loader.extractUserLimit(license.getFeatures());
        long usedSeats = countBillableSeats();

        boolean whiteLabelEnabled = isWhiteLabelEnabled();
        boolean expired = license.isExpired();

        boolean mobileAllowed = true;
        String mobileReason = "OK";

        if (expired) {
            mobileAllowed = false;
            mobileReason = "LICENSE_EXPIRED";
        } else if (!whiteLabelEnabled) {
            mobileAllowed = false;
            mobileReason = "MOBILE_NOT_ALLOWED";
        }

        OrganizationSettings org = orgRepo.findTopByOrderByIdAsc().orElse(null);

        boolean brandingConfigured = org != null && org.getLogoUrl() != null;
        boolean forceSetup = whiteLabelEnabled && !brandingConfigured;

        return LicenseUsageResponse.builder()
                .product(license.getProduct())
                .plan(license.getPlan())
                .licensedSeats(licensedSeats)
                .usedSeats(usedSeats)
                .availableSeats(Math.max(licensedSeats - usedSeats, 0))
                .expiresAt(license.getExpiresAt())
                .expired(expired)
                .whiteLabelEnabled(whiteLabelEnabled)

                .organizationName(org != null ? org.getBrandName() : null)
                .domainName(org != null ? org.getDomain() : null)
                .supportEmail(org != null ? org.getSupportEmail() : null)
                .logoUrl(org != null ? org.getLogoUrl() : null)

                .brandingConfigured(brandingConfigured)
                .forceSetup(forceSetup)
                .mobileAllowed(mobileAllowed)
                .mobileReason(mobileReason)
                .build();
    }

    private long countBillableSeats() {
        return userRepository.countActiveUsersExcludingRole(EXCLUDED_SEAT_ROLE);
    }
}
