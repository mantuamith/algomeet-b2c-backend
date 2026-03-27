package com.algomeet.userservice.license.licensegaurd;

import com.algoframe.licensing.offline.model.VerifiedLicense;
import com.algomeet.userservice.exception.LicenseException;
import com.algomeet.userservice.license.LicenseComplianceState;
import com.algomeet.userservice.license.LicenseRuntimeLoader;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class LicenseGuard {

    private final LicenseRuntimeLoader loader;
    private final LicenseComplianceState complianceState;

    /**
     * Ensures license exists and is not expired.
     * Call this before any licensed operation.
     */
    public void assertLicenseActive() {

        VerifiedLicense license = loader.getLicense();

        if (license == null) {
            throw new LicenseException("License not loaded");
        }

        if (license.isExpired()) {
            throw new LicenseException("License expired");
        }

        if (complianceState.isOverLimit()) {
            throw new LicenseException(
                    "License violation: " + complianceState.getExcessUsers() +
                            " users over limit. Please remove users."
            );
        }
    }
}
