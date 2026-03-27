package com.algomeet.userservice.license;

import com.algoframe.licensing.offline.crypto.PublicKeyProvider;
import com.algoframe.licensing.offline.model.VerifiedLicense;
import com.algoframe.licensing.offline.verify.LicenseVerifier;
import com.algomeet.userservice.config.LicenseProperties;
import com.algomeet.userservice.exception.LicenseException;
import com.algomeet.userservice.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;

@Service
@RequiredArgsConstructor
@Slf4j
public class LicenseManagementService {

    private final PublicKeyProvider keyProvider;
    private final LicenseProperties properties;
    private final LicenseRuntimeLoader loader;
    private final UserRepository userRepository;

    public String uploadAndValidate(MultipartFile file) throws Exception {

        // 1. TEMP READ (do NOT overwrite yet)
        byte[] bytes = file.getBytes();

        VerifiedLicense newLicense = LicenseVerifier.verify(
                bytes,
                keyProvider,
                properties.getProductCode()
        );

        if (newLicense.isExpired()) {
            throw new LicenseException("Uploaded license is expired");
        }

        // 2. Extract seat limit
        int newSeats = extractUserLimit(newLicense.getFeatures());

        // 3. Current usage
        long currentUsers = userRepository.countByIsDeletedFalse();

        // 4. VALIDATION RULE
        if (newSeats < currentUsers) {

            long excess = currentUsers - newSeats;

            throw new LicenseException(
                    "License rejected: Active users exceed new limit. " +
                    "Current=" + currentUsers +
                    ", NewLimit=" + newSeats +
                    ", Remove at least " + excess + " users or upgrade license."
            );
        }

        // 5. SAVE FILE (ONLY NOW)
        Path path = Path.of(properties.getLicenseFilePath());
        Files.write(path, bytes);

        // 6. Reload runtime
        loader.reload();

        log.info("✅ License upgraded successfully. Seats={}", newSeats);

        return "License updated successfully. Seats=" + newSeats;
    }

    private int extractUserLimit(Set<String> features) {
        return features.stream()
                .filter(f -> f.startsWith("USER_LIMIT_"))
                .findFirst()
                .map(f -> f.substring("USER_LIMIT_".length()))
                .map(Integer::parseInt)
                .orElseThrow(() ->
                        new LicenseException("USER_LIMIT missing in license")
                );
    }
}