package com.algomeet.authservice.dto;

import com.algomeet.authservice.enums.DeviceType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class AppleSignInRequest {

    @NotBlank(message = "identityToken is required")
    private String identityToken;

    @NotBlank(message = "Device ID is required")
    private String deviceId;

    @NotNull(message = "deviceType is required and must be one of [WEB, ANDROID, IOS, DESKTOP]")
    private DeviceType deviceType;

    /**
     * Apple only includes the user's name in the authorization payload the
     * very first time they consent, and only on the client — the server
     * must be told separately if it wants to store it.
     */
    private String firstName;
    private String lastName;

    /** Optional FCM registration token for push notifications */
    private String deviceToken;
}
