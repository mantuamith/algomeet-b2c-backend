package com.algomeet.userservice.service;

import com.algomeet.userservice.config.BrandingProperties;
import com.algomeet.userservice.model.TenantBranding;
import com.algomeet.userservice.repository.TenantBrandingRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

@Service
@RequiredArgsConstructor
public class BrandingService {

    private final TenantBrandingRepository repository;
    private final BrandingProperties brandingProperties;

    private static final Integer TENANT_ID = 0;

    public boolean isConfigured() {
        return repository.findByTenantId(TENANT_ID)
                .map(TenantBranding::isLogoUploaded)
                .orElse(false);
    }

    public String saveLogo(MultipartFile file) throws Exception {

        String dirPath = brandingProperties.getStoragePath();
        String fileName = brandingProperties.getLogoFileName();

        Path dir = Paths.get(dirPath);

        if (!Files.exists(dir)) {
            Files.createDirectories(dir);
        }

        Path filePath = dir.resolve(fileName);

        Files.write(filePath, file.getBytes());

        TenantBranding branding = repository
                .findByTenantId(TENANT_ID)
                .orElse(new TenantBranding());

        branding.setTenantId(TENANT_ID);
        branding.setLogoUploaded(true);
        branding.setLogoPath(filePath.toString());

        repository.save(branding);

        return brandingProperties.getPublicUrl() + "/" + fileName;
    }
}