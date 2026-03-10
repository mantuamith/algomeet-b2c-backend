//package com.algomeet.userservice.license;
//
//import com.algoframe.licensing.offline.crypto.PublicKeyProvider;
//import com.algoframe.licensing.offline.model.VerifiedLicense;
//import com.algoframe.licensing.offline.verify.LicenseVerifier;
//import com.algomeet.userservice.config.LicenseProperties;
//import jakarta.annotation.PostConstruct;
//import lombok.extern.slf4j.Slf4j;
//import org.springframework.stereotype.Component;
//
//import java.nio.file.Files;
//import java.nio.file.Path;
//
//@Slf4j
//@Component
//public class LicenseRuntimeLoader {
//
//    private final PublicKeyProvider keyProvider;
//    private final LicenseProperties properties;
//
//    private volatile VerifiedLicense verifiedLicense;
//
//    public LicenseRuntimeLoader(
//            PublicKeyProvider keyProvider,
//            LicenseProperties properties
//    ) {
//        this.keyProvider = keyProvider;
//        this.properties = properties;
//    }
//
//    @PostConstruct
//    public void load() {
//        reload(); // load at startup
//    }
//
//    public synchronized void reload() {
//        try {
//            byte[] file = Files.readAllBytes(
//                    Path.of(properties.getLicenseFilePath())
//            );
//
//            VerifiedLicense newLicense = LicenseVerifier.verify(
//                    file,
//                    keyProvider,
//                    properties.getProductCode()
//            );
//
//            if (newLicense.isExpired()) {
//                throw new IllegalStateException("License expired");
//            }
//
//            this.verifiedLicense = newLicense;
//
//            log.info("License reloaded successfully. Plan={}, Expires={}",
//                    newLicense.getPlan(),
//                    newLicense.getExpiresAt());
//
//        } catch (Exception e) {
//            log.error("License reload failed", e);
//            throw new RuntimeException("License reload failed", e);
//        }
//    }
//
//    public VerifiedLicense getLicense() {
//        return verifiedLicense;
//    }
//}
