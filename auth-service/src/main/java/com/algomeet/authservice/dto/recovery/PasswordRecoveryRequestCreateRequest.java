package com.algomeet.authservice.dto.recovery;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class PasswordRecoveryRequestCreateRequest {
    @NotBlank(message = "Login is required")
    private String login;
    private String reason;
}
