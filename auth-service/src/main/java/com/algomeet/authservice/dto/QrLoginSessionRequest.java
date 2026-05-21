package com.algomeet.authservice.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class QrLoginSessionRequest {

    @NotBlank(message = "Device ID is required")
    @Schema(description = "Stable client-generated identifier for the web session.", example = "web-chrome-macbook-01")
    private String deviceId;

    @Schema(description = "Friendly label shown on the approving mobile device.", example = "Chrome on macOS")
    private String deviceName;
}
