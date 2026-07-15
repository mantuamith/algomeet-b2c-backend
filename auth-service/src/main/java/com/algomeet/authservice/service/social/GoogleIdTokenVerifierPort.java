package com.algomeet.authservice.service.social;

import com.algomeet.authservice.dto.SocialIdentity;

/**
 * Verifies a Google ID token and extracts the caller's identity.
 * Kept as an interface so SocialAuthService can be unit tested without
 * hitting Google's servers or dealing with real signed tokens.
 */
public interface GoogleIdTokenVerifierPort {
    SocialIdentity verify(String idToken);
}
