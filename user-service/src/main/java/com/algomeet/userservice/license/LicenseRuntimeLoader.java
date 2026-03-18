package com.algomeet.userservice.license;

import com.algoframe.licensing.offline.crypto.PublicKeyProvider;
import com.algoframe.licensing.offline.model.VerifiedLicense;
import com.algoframe.licensing.offline.verify.LicenseVerifier;
import com.algomeet.userservice.config.LicenseProperties;
import com.algomeet.userservice.exception.LicenseException;
import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.nio.file.Files;
import java.nio.file.Path;

@Slf4j
@Component
@EnableScheduling
public class LicenseRuntimeLoader {

    private final PublicKeyProvider keyProvider;
    private final LicenseProperties properties;

    private volatile VerifiedLicense verifiedLicense;

    // ✅ Track file modification
    private volatile long lastModified = 0;

    public LicenseRuntimeLoader(
            PublicKeyProvider keyProvider,
            LicenseProperties properties
    ) {
        this.keyProvider = keyProvider;
        this.properties = properties;
    }

    // ---------------- INIT ----------------
    @PostConstruct
    public void load() {
        reload();
    }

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

            // ✅ Check last modified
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

            // ✅ Update cache only if valid
            this.verifiedLicense = newLicense;
            this.lastModified = currentModified;

            log.info("License reloaded successfully. Plan={}, Expires={}",
                    newLicense.getPlan(),
                    newLicense.getExpiresAt());

        } catch (LicenseException e) {
            throw e;
        } catch (Exception e) {

            log.error("License reload failed", e);

            // ❗ If no license loaded at all → fail hard
            if (this.verifiedLicense == null) {
                throw new LicenseException("License not available at startup");
            }

            // ✅ Otherwise continue using old license
        }
    }

    // ---------------- GET ----------------
    public VerifiedLicense getLicense() {

        if (verifiedLicense == null) {
            throw new LicenseException("License not loaded");
        }

        return verifiedLicense;
    }
}