//package com.algomeet.userservice.config;
//
//import com.algoframe.licensing.offline.crypto.FileSystemPublicKeyProvider;
//import com.algoframe.licensing.offline.crypto.PublicKeyProvider;
//import org.springframework.context.annotation.Bean;
//import org.springframework.context.annotation.Configuration;
//
//import java.nio.file.Path;
//import java.util.Map;
//
//@Configuration
//public class LicenseCryptoConfig {
//
//    @Bean
//    public PublicKeyProvider publicKeyProvider(
//            LicenseProperties properties
//    ) {
//
//        FileSystemPublicKeyProvider provider =
//                new FileSystemPublicKeyProvider();
//
//        Map<String, String> keys = properties.getPublicKeys();
//
//        if (keys == null || keys.isEmpty()) {
//            throw new IllegalStateException(
//                    "No public keys configured for license verification"
//            );
//        }
//
//        keys.forEach((keyId, path) ->
//                provider.register(
//                        keyId,
//                        Path.of(path)
//                )
//        );
//
//        return provider;
//    }
//}
