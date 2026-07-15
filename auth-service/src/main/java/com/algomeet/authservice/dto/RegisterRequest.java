package com.algomeet.authservice.dto;

import com.algomeet.authservice.enums.DeviceType;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class RegisterRequest {

    @NotBlank(message = "Email is required")
    @Email(message = "Email must be valid")
    private String email;

    @NotBlank(message = "Password is required")
    @Size(min = 8, message = "Password must be at least 8 characters")
    private String password;

    /** Optional — derived from the email local-part when blank. */
    private String username;

    private String firstName;
    private String lastName;

    @NotBlank(message = "Device ID is required")
    private String deviceId;

    @NotNull(message = "deviceType is required and must be one of [WEB, ANDROID, IOS, DESKTOP]")
    private DeviceType deviceType;

    /** Optional FCM registration token for push notifications */
    private String deviceToken;

    /** User preferred language */
    private String lang;
}
