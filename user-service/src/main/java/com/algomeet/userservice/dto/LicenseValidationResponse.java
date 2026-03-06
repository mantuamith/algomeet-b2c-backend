package com.algomeet.userservice.dto;

public class LicenseValidationResponse {

    private boolean allowed;
    private String code;
    private String message;

    public LicenseValidationResponse(boolean allowed, String code, String message) {
        this.allowed = allowed;
        this.code = code;
        this.message = message;
    }

    public boolean isAllowed() { return allowed; }
    public String getCode() { return code; }
    public String getMessage() { return message; }
}
