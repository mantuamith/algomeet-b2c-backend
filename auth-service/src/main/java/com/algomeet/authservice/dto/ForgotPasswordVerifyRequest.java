package com.algomeet.authservice.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class ForgotPasswordVerifyRequest {
    @NotBlank
    private String login;
    @NotBlank
    private String securityQuestionId;
    @NotBlank
    private String answer;
}
