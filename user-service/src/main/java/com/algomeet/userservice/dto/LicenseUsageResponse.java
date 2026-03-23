package com.algomeet.userservice.dto;

import lombok.Builder;
import lombok.Data;

import java.time.Instant;

@Data
@Builder
public class LicenseUsageResponse {
    private String product;
    private String plan;

    private long licensedSeats;
    private long usedSeats;
    private long availableSeats;

    private Instant expiresAt;
    private boolean expired;

    private boolean whiteLabelEnabled;

    // ORG
    private String organizationName;
    private String domainName;
    private String supportEmail;
    private String logoUrl;

    // FLAGS
    private boolean brandingConfigured;
    private boolean forceSetup;

    private boolean mobileAllowed;
    private String mobileReason;
}
