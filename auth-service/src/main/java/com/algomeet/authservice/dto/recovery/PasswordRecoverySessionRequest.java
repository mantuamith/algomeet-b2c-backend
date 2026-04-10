package com.algomeet.authservice.dto.recovery;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class PasswordRecoverySessionRequest {
    @NotBlank(message = "Login is required")
    private String login;
}
