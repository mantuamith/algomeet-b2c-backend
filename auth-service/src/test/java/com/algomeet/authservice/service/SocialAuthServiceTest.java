package com.algomeet.authservice.service;

import com.algomeet.authservice.client.UserClient;
import com.algomeet.authservice.dto.AppleSignInRequest;
import com.algomeet.authservice.dto.AuthResponse;
import com.algomeet.authservice.dto.CreateUserResult;
import com.algomeet.authservice.dto.GoogleSignInRequest;
import com.algomeet.authservice.dto.SocialIdentity;
import com.algomeet.authservice.dto.UserRequest;
import com.algomeet.authservice.dto.UserResponse;
import com.algomeet.authservice.enums.DeviceType;
import com.algomeet.authservice.service.social.AppleIdTokenVerifierPort;
import com.algomeet.authservice.service.social.GoogleIdTokenVerifierPort;
import feign.FeignException;
import feign.Request;
import feign.RequestTemplate;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SocialAuthServiceTest {

    @Mock private GoogleIdTokenVerifierPort googleVerifier;
    @Mock private AppleIdTokenVerifierPort appleVerifier;
    @Mock private UserClient userClient;
    @Mock private AuthService authService;
    @Mock private PasswordEncoder passwordEncoder;

    private SocialAuthService socialAuthService;

    private SocialAuthService service() {
        return new SocialAuthService(googleVerifier, appleVerifier, userClient, authService, passwordEncoder);
    }

    private GoogleSignInRequest googleRequest() {
        GoogleSignInRequest request = new GoogleSignInRequest();
        request.setIdToken("token-abc");
        request.setDeviceId("device-1");
        request.setDeviceType(DeviceType.ANDROID);
        return request;
    }

    @Test
    void signInWithGoogleReturnsTokensForUserAlreadyLinkedBySub() {
        socialAuthService = service();

        SocialIdentity identity = new SocialIdentity("google-sub-1", "user@example.com", true, "Jane", "Doe");
        when(googleVerifier.verify("token-abc")).thenReturn(identity);

        UserResponse existing = UserResponse.builder().id(5L).email("user@example.com").build();
        when(userClient.getUserByGoogleSub("google-sub-1")).thenReturn(existing);

        AuthResponse expected = AuthResponse.builder().success(true).build();
        when(authService.issueTokensFor(existing, "device-1", false)).thenReturn(expected);

        AuthResponse result = socialAuthService.signInWithGoogle(googleRequest());

        assertEquals(expected, result);
        verify(userClient, never()).createUser(any());
        verify(userClient, never()).linkSocialAccount(any(), anyString(), anyString());
    }

    @Test
    void signInWithGoogleLinksExistingAccountFoundByEmail() {
        socialAuthService = service();

        SocialIdentity identity = new SocialIdentity("google-sub-2", "existing@example.com", true, "Jane", "Doe");
        when(googleVerifier.verify("token-abc")).thenReturn(identity);
        when(userClient.getUserByGoogleSub("google-sub-2")).thenThrow(notFound());

        UserResponse existingByEmail = UserResponse.builder().id(11L).email("existing@example.com").build();
        when(userClient.getUserByLogin("existing@example.com")).thenReturn(existingByEmail);

        UserResponse linked = UserResponse.builder().id(11L).email("existing@example.com").build();
        when(userClient.linkSocialAccount(11L, "GOOGLE", "google-sub-2")).thenReturn(linked);

        AuthResponse expected = AuthResponse.builder().success(true).build();
        when(authService.issueTokensFor(linked, "device-1", false)).thenReturn(expected);

        AuthResponse result = socialAuthService.signInWithGoogle(googleRequest());

        assertEquals(expected, result);
        verify(userClient, never()).createUser(any());
    }

    @Test
    void signInWithGoogleCreatesNewAccountWhenNoMatchFound() {
        socialAuthService = service();

        SocialIdentity identity = new SocialIdentity("google-sub-3", "brandnew@example.com", true, "Jane", "Doe");
        when(googleVerifier.verify("token-abc")).thenReturn(identity);
        when(userClient.getUserByGoogleSub("google-sub-3")).thenThrow(notFound());
        when(userClient.getUserByLogin("brandnew@example.com")).thenThrow(notFound());
        when(passwordEncoder.encode(anyString())).thenReturn("hashed");

        UserResponse created = UserResponse.builder().id(20L).email("brandnew@example.com").build();
        CreateUserResult createResult = new CreateUserResult();
        createResult.setUser(created);
        when(userClient.createUser(any(UserRequest.class))).thenReturn(createResult);

        AuthResponse expected = AuthResponse.builder().success(true).build();
        when(authService.issueTokensFor(created, "device-1", false)).thenReturn(expected);

        AuthResponse result = socialAuthService.signInWithGoogle(googleRequest());

        assertEquals(expected, result);

        ArgumentCaptor<UserRequest> captor = ArgumentCaptor.forClass(UserRequest.class);
        verify(userClient).createUser(captor.capture());
        UserRequest sent = captor.getValue();
        assertEquals("brandnew@example.com", sent.getEmail());
        assertEquals("google-sub-3", sent.getGoogleSub());
        assertEquals("USER", sent.getRole());
        assertEquals(Boolean.TRUE, sent.getIsEmailVerified());
    }

    @Test
    void signInWithGoogleRejectsProviderResponseMissingEmail() {
        socialAuthService = service();

        SocialIdentity identity = new SocialIdentity("google-sub-4", null, false, null, null);
        when(googleVerifier.verify("token-abc")).thenReturn(identity);
        when(userClient.getUserByGoogleSub("google-sub-4")).thenThrow(notFound());

        assertThrows(ResponseStatusException.class, () -> socialAuthService.signInWithGoogle(googleRequest()));

        verify(userClient, never()).createUser(any());
    }

    @Test
    void signInWithAppleUsesClientSuppliedNameHintsForNewAccount() {
        socialAuthService = service();

        AppleSignInRequest request = new AppleSignInRequest();
        request.setIdentityToken("apple-token");
        request.setDeviceId("device-9");
        request.setDeviceType(DeviceType.IOS);
        request.setFirstName("Jordan");
        request.setLastName("Lee");

        SocialIdentity identity = new SocialIdentity("apple-sub-1", "jordan@example.com", true, "Jordan", "Lee");
        when(appleVerifier.verify("apple-token", "Jordan", "Lee")).thenReturn(identity);
        when(userClient.getUserByAppleSub("apple-sub-1")).thenThrow(notFound());
        when(userClient.getUserByLogin("jordan@example.com")).thenThrow(notFound());
        when(passwordEncoder.encode(anyString())).thenReturn("hashed");

        UserResponse created = UserResponse.builder().id(30L).email("jordan@example.com").build();
        CreateUserResult createResult = new CreateUserResult();
        createResult.setUser(created);
        when(userClient.createUser(any(UserRequest.class))).thenReturn(createResult);

        AuthResponse expected = AuthResponse.builder().success(true).build();
        when(authService.issueTokensFor(created, "device-9", false)).thenReturn(expected);

        AuthResponse result = socialAuthService.signInWithApple(request);

        assertEquals(expected, result);

        ArgumentCaptor<UserRequest> captor = ArgumentCaptor.forClass(UserRequest.class);
        verify(userClient).createUser(captor.capture());
        assertEquals("apple-sub-1", captor.getValue().getAppleSub());
        assertEquals("Jordan", captor.getValue().getFirstName());
    }

    private static FeignException.NotFound notFound() {
        Request req = Request.create(Request.HttpMethod.GET, "/internal/users",
                Map.of(), null, StandardCharsets.UTF_8, new RequestTemplate());
        return new FeignException.NotFound("not found", req, null, null);
    }
}
