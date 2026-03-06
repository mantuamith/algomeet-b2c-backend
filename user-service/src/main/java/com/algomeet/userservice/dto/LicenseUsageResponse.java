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
}
