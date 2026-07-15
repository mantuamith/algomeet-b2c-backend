package com.algomeet.authservice.dto;

import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Mirrors the JSON shape returned by user-service's POST /internal/users.
 */
@Data
@NoArgsConstructor
public class CreateUserResult {
    private String code;
    private String message;
    private UserResponse user;
}
