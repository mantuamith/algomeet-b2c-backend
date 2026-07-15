package com.algomeet.authservice.dto;

/**
 * Verified identity extracted from a Google ID token or Apple identity token.
 */
public record SocialIdentity(
        String sub,
        String email,
        boolean emailVerified,
        String firstName,
        String lastName
) {}
