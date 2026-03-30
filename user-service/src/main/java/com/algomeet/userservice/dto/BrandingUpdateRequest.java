package com.algomeet.userservice.dto;

public record BrandingUpdateRequest(
        String brandName,
        String domain,
        String supportEmail,
        String supportPhone
) {}