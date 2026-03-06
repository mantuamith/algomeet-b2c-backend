package com.algomeet.authservice.dto;

import lombok.Data;

@Data
public class FirstPasswordResetRequest {
    private String login;
    private String newPassword;
}
