package com.algomeet.userservice.license;

import com.algoframe.licensing.offline.crypto.PublicKeyProvider;
import com.algoframe.licensing.offline.model.VerifiedLicense;
import com.algoframe.licensing.offline.verify.LicenseVerifier;
import com.algomeet.userservice.config.LicenseProperties;
import com.algomeet.userservice.exception.LicenseException;
import com.algomeet.userservice.license.licensegaurd.LicenseGuard;
import com.algomeet.userservice.repository.UserRepository;
import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;

@Component
@EnableScheduling
@Slf4j
public class LicenseRuntimeLoader {

    private final PublicKeyProvider keyProvider;
    private final LicenseProperties properties;
    private final LicenseComplianceState complianceState;
    private final UserRepository userRepository;

    private volatile VerifiedLicense verifiedLicense;
    private volatile long lastModified = 0;

    public LicenseRuntimeLoader(
            PublicKeyProvider keyProvider,
            LicenseProperties properties,
            LicenseComplianceState complianceState,
            UserRepository userRepository
    ) {
        this.keyProvider = keyProvider;
        this.properties = properties;
        this.complianceState = complianceState;
        this.userRepository = userRepository;
    }

//    // ---------------- INIT ----------------
//    @PostConstruct
//    public void load() {
//        reload();
//    }

    // ---------------- AUTO REFRESH ----------------
    @Scheduled(fixedDelayString = "${license.refresh.ms:86400000}")
    public void autoRefresh() {
        try {
            log.info("Auto refreshing license...");
            reload();
        } catch (Exception e) {
            log.error("License auto-refresh failed. Using last valid license", e);
        }
    }

    // ---------------- RELOAD ----------------
    public synchronized void reload() {

        try {
            Path path = Path.of(properties.getLicenseFilePath());

            long currentModified = Files.getLastModifiedTime(path).toMillis();

            if (currentModified == lastModified) {
                log.debug("License file unchanged. Skipping reload.");
                return;
            }

            byte[] file = Files.readAllBytes(path);

            VerifiedLicense newLicense = LicenseVerifier.verify(
                    file,
                    keyProvider,
                    properties.getProductCode()
            );

            if (newLicense.isExpired()) {
                throw new LicenseException("License expired");
            }

            // ✅ Update license
            this.verifiedLicense = newLicense;
            this.lastModified = currentModified;

            // ✅ Validate AFTER loading
            validateSeatCompliance(newLicense);

            log.info("License reloaded successfully. Plan={}, Expires={}",
                    newLicense.getPlan(),
                    newLicense.getExpiresAt());

        } catch (LicenseException e) {
            throw e;
        } catch (Exception e) {

            log.error("License reload failed", e);

            if (this.verifiedLicense == null) {
                throw new LicenseException("License not available at startup");
            }
        }
    }

    // ---------------- COMPLIANCE ----------------
    private void validateSeatCompliance(VerifiedLicense license) {

        int licensedSeats = extractUserLimit(license.getFeatures());
        long usedSeats = userRepository.countByIsDeletedFalse();

        if (usedSeats > licensedSeats) {

            long excess = usedSeats - licensedSeats;

            log.error("🚨 LICENSE VIOLATION: {} users over limit", excess);

            complianceState.setOverLimit(true);
            complianceState.setExcessUsers(excess);

        } else {
            complianceState.setOverLimit(false);
            complianceState.setExcessUsers(0);
        }
    }

    // ---------------- UTIL ----------------
    public int extractUserLimit(Set<String> features) {

        if (features == null || features.isEmpty()) {
            throw new IllegalStateException("License has no features defined");
        }

        return features.stream()
                .filter(f -> f.startsWith("USER_LIMIT_"))
                .findFirst()
                .map(f -> f.substring("USER_LIMIT_".length()))
                .map(Integer::parseInt)
                .orElseThrow(() ->
                        new IllegalStateException("USER_LIMIT feature missing")
                );
    }

    // ---------------- GET ----------------
    public VerifiedLicense getLicense() {

        if (verifiedLicense == null) {
            throw new LicenseException("License not loaded");
        }

        return verifiedLicense;
    }
}