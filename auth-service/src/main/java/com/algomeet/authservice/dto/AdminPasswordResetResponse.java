package com.algomeet.authservice.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AdminPasswordResetResponse {
    private Long userId;
    private String username;
    private String email;
    private boolean passwordResetRequired;
}
