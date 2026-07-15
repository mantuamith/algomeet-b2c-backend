package com.algomeet.authservice.service.social;

import com.algomeet.authservice.dto.SocialIdentity;

/**
 * Verifies an Apple identity token and extracts the caller's identity.
 * Kept as an interface so SocialAuthService can be unit tested without
 * hitting Apple's JWKS endpoint or dealing with real signed tokens.
 */
public interface AppleIdTokenVerifierPort {
    /**
     * @param firstNameHint client-supplied given name (Apple only sends this
     *                      once, to the client, on first consent — not in the token)
     * @param lastNameHint  client-supplied family name, same caveat as above
     */
    SocialIdentity verify(String identityToken, String firstNameHint, String lastNameHint);
}
