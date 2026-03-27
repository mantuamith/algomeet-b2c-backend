package com.algomeet.userservice.dto;

public record BrandingStatusResponse(
        boolean whiteLabelEnabled,
        boolean logoConfigured,
        boolean forceSetup
) {}