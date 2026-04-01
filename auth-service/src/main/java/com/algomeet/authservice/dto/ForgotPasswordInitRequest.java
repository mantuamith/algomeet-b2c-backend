package com.algomeet.authservice.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class ForgotPasswordInitRequest {
    @NotBlank
    private String login;
}
