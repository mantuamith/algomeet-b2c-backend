package com.algomeet.authservice.service;

import com.algomeet.authservice.client.UserClient;
import com.algomeet.authservice.dto.AppleSignInRequest;
import com.algomeet.authservice.dto.AuthResponse;
import com.algomeet.authservice.dto.CreateUserResult;
import com.algomeet.authservice.dto.GoogleSignInRequest;
import com.algomeet.authservice.dto.SocialIdentity;
import com.algomeet.authservice.dto.UserRequest;
import com.algomeet.authservice.dto.UserResponse;
import com.algomeet.authservice.service.social.AppleIdTokenVerifierPort;
import com.algomeet.authservice.service.social.GoogleIdTokenVerifierPort;
import com.algomeet.authservice.util.UsernameGenerator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.server.ResponseStatusException;

import java.util.Locale;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class SocialAuthService {

    private static final String GOOGLE = "GOOGLE";
    private static final String APPLE = "APPLE";

    private final GoogleIdTokenVerifierPort googleVerifier;
    private final AppleIdTokenVerifierPort appleVerifier;
    private final UserClient userClient;
    private final AuthService authService;
    private final PasswordEncoder passwordEncoder;

    public AuthResponse signInWithGoogle(GoogleSignInRequest request) {
        SocialIdentity identity = googleVerifier.verify(request.getIdToken());
        UserResponse user = findOrCreate(GOOGLE, identity);
        updateDeviceToken(user, request.getDeviceType().name(), request.getDeviceToken());
        return authService.issueTokensFor(user, request.getDeviceId(), false);
    }

    public AuthResponse signInWithApple(AppleSignInRequest request) {
        SocialIdentity identity = appleVerifier.verify(
                request.getIdentityToken(), request.getFirstName(), request.getLastName());
        UserResponse user = findOrCreate(APPLE, identity);
        updateDeviceToken(user, request.getDeviceType().name(), request.getDeviceToken());
        return authService.issueTokensFor(user, request.getDeviceId(), false);
    }

    private void updateDeviceToken(UserResponse user, String deviceType, String deviceToken) {
        if (!StringUtils.hasText(deviceToken)) {
            return;
        }
        try {
            userClient.updateDeviceTypeAndToken(user.getId(), deviceType, deviceToken);
        } catch (Exception ex) {
            log.warn("SOCIAL_SIGN_IN: failed to update device token userId={} reason={}",
                    user.getId(), ex.getMessage());
        }
    }

    private UserResponse findOrCreate(String provider, SocialIdentity identity) {

        UserResponse bySub = findBySub(provider, identity.sub());
        if (bySub != null) {
            return bySub;
        }

        UserResponse byEmail = findByEmail(identity.email());
        if (byEmail != null) {
            log.info("Linking {} account to existing user found by email", provider);
            return userClient.linkSocialAccount(byEmail.getId(), provider, identity.sub());
        }

        return createSocialUser(provider, identity);
    }

    private UserResponse findBySub(String provider, String sub) {
        if (sub == null || sub.isBlank()) {
            return null;
        }
        try {
            return GOOGLE.equals(provider)
                    ? userClient.getUserByGoogleSub(sub)
                    : userClient.getUserByAppleSub(sub);
        } catch (feign.FeignException.NotFound nf) {
            return null;
        }
    }

    private UserResponse findByEmail(String email) {
        if (email == null || email.isBlank()) {
            return null;
        }
        try {
            return userClient.getUserByLogin(email.trim().toLowerCase(Locale.ROOT));
        } catch (feign.FeignException.NotFound nf) {
            return null;
        }
    }

    private UserResponse createSocialUser(String provider, SocialIdentity identity) {
        if (identity.email() == null || identity.email().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    provider + " did not provide an email for this account");
        }

        String email = identity.email().trim().toLowerCase(Locale.ROOT);
        String username = UsernameGenerator.fromEmail(email);
        // Social-only accounts get an unusable random password hash so
        // password-based login naturally fails for them (no null-password
        // special-casing needed anywhere else in the login flow).
        String unusablePassword = passwordEncoder.encode(UUID.randomUUID().toString());

        UserRequest.UserRequestBuilder builder = UserRequest.builder()
                .email(email)
                .username(username)
                .password(unusablePassword)
                .firstName(identity.firstName())
                .lastName(identity.lastName())
                .role("USER")
                .lang("en")
                .isEmailVerified(identity.emailVerified());

        if (GOOGLE.equals(provider)) {
            builder.googleSub(identity.sub());
        } else {
            builder.appleSub(identity.sub());
        }

        CreateUserResult result = userClient.createUser(builder.build());
        return result.getUser();
    }
}
