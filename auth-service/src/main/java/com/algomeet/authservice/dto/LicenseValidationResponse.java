package com.algomeet.authservice.dto;

import lombok.Data;

@Data
public class LicenseValidationResponse {
    private boolean allowed;
    private String code;
    private String message;
}
