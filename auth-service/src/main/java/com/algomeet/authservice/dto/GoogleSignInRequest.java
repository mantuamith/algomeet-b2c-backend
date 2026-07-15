package com.algomeet.authservice.dto;

import com.algomeet.authservice.enums.DeviceType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class GoogleSignInRequest {

    @NotBlank(message = "idToken is required")
    private String idToken;

    @NotBlank(message = "Device ID is required")
    private String deviceId;

    @NotNull(message = "deviceType is required and must be one of [WEB, ANDROID, IOS, DESKTOP]")
    private DeviceType deviceType;

    /** Optional FCM registration token for push notifications */
    private String deviceToken;
}
