package com.algomeet.userservice.controller.openapi;

import com.algomeet.userservice.config.BrandingProperties;

import lombok.RequiredArgsConstructor;

import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.nio.file.Path;
import java.nio.file.Paths;

@RequestMapping("/api")
@RequiredArgsConstructor
@RestController
public class BrandingPublicController {

    private final BrandingProperties brandingProperties;

    @GetMapping("${algomeet.branding.public-url}/{fileName}")
    public ResponseEntity<Resource> getLogo(@PathVariable String fileName) throws Exception {

        Path path = Paths.get(brandingProperties.getStoragePath(), fileName);

        Resource resource = new UrlResource(path.toUri());

        if (!resource.exists()) {
            throw new RuntimeException("Logo not found");
        }

        return ResponseEntity.ok()
                .contentType(MediaType.IMAGE_PNG)
                .body(resource);
    }
}