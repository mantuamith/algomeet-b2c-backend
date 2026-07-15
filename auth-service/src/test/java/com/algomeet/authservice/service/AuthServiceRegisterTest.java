package com.algomeet.authservice.service;

import com.algomeet.authservice.client.SubscriptionClient;
import com.algomeet.authservice.client.UserClient;
import com.algomeet.authservice.dto.AuthResponse;
import com.algomeet.authservice.dto.CreateUserResult;
import com.algomeet.authservice.dto.RegisterRequest;
import com.algomeet.authservice.dto.UserRequest;
import com.algomeet.authservice.dto.UserResponse;
import com.algomeet.authservice.enums.DeviceType;
import com.algomeet.authservice.enums.ResponseCode;
import com.algomeet.authservice.exception.UserAlreadyExistsException;
import com.algomeet.authservice.session.SidCache;
import com.algomeet.authservice.token.RefreshTokenStore;
import com.algomeet.authservice.util.JwtUtil;
import com.algomeet.authservice.util.MessageUtil;
import com.fasterxml.jackson.databind.ObjectMapper;
import feign.FeignException;
import feign.Request;
import feign.RequestTemplate;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.support.ReloadableResourceBundleMessageSource;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthServiceRegisterTest {

    @Mock private UserClient userClient;
    @Mock private PasswordEncoder passwordEncoder;
    @Mock private JwtUtil jwtUtil;
    @Mock private RefreshTokenStore refreshTokenStore;
    @Mock private ObjectMapper objectMapper;
    @Mock private SidCache sidCache;
    @Mock private SubscriptionClient subscriptionClient;

    private AuthService authService;

    @BeforeAll
    static void initMessageSource() {
        ReloadableResourceBundleMessageSource messageSource = new ReloadableResourceBundleMessageSource();
        messageSource.setBasename("classpath:i18n/messages");
        messageSource.setDefaultEncoding("UTF-8");
        messageSource.setDefaultLocale(Locale.US);
        new MessageUtil(messageSource);
    }

    @BeforeEach
    void setUp() {
        authService = new AuthService(
                userClient, passwordEncoder, jwtUtil, refreshTokenStore,
                objectMapper, sidCache, subscriptionClient
        );
    }

    private RegisterRequest validRequest() {
        RegisterRequest request = new RegisterRequest();
        request.setEmail("New.User@Example.com");
        request.setPassword("Sup3rSecret!");
        request.setDeviceId("device-1");
        request.setDeviceType(DeviceType.WEB);
        return request;
    }

    @Test
    void registerCreatesUserAndIssuesTokensWithRegisterSuccessCode() {
        RegisterRequest request = validRequest();

        when(userClient.getUserByLogin(anyString())).thenThrow(notFound());

        UserResponse createdUser = UserResponse.builder()
                .id(42L)
                .email("new.user@example.com")
                .username("newuser-abc123")
                .userKey(UUID.randomUUID())
                .build();
        CreateUserResult createResult = new CreateUserResult();
        createResult.setUser(createdUser);
        when(userClient.createUser(any(UserRequest.class))).thenReturn(createResult);

        when(userClient.startSession(eq(42L), eq("device-1"), eq(null)))
                .thenReturn(Map.of("sid", "sid-123"));
        when(jwtUtil.generateToken(eq(createdUser), eq("sid-123"))).thenReturn("access-token");
        when(jwtUtil.generateRefreshToken(eq(createdUser), eq("sid-123"))).thenReturn("refresh-token");

        AuthResponse response = authService.register(request);

        assertTrue(response.isSuccess());
        assertEquals(ResponseCode.AUTH_REGISTER_SUCCESS.getCode(), response.getCode());
        assertEquals("access-token", response.getAccessToken());
        assertEquals("refresh-token", response.getRefreshToken());
        assertEquals(createdUser, response.getUser());

        verify(refreshTokenStore).save("refresh-token", "new.user@example.com");
    }

    @Test
    void registerNormalizesEmailAndGeneratesUsernameWhenBlank() {
        RegisterRequest request = validRequest();
        request.setUsername(null);

        when(userClient.getUserByLogin(anyString())).thenThrow(notFound());

        UserResponse createdUser = UserResponse.builder().id(1L).email("new.user@example.com").build();
        CreateUserResult createResult = new CreateUserResult();
        createResult.setUser(createdUser);
        when(userClient.createUser(any(UserRequest.class))).thenReturn(createResult);
        when(userClient.startSession(any(), any(), any())).thenReturn(Map.of("sid", "sid-1"));

        authService.register(request);

        ArgumentCaptor<UserRequest> captor = ArgumentCaptor.forClass(UserRequest.class);
        verify(userClient).createUser(captor.capture());

        UserRequest sent = captor.getValue();
        assertEquals("new.user@example.com", sent.getEmail());
        assertTrue(sent.getUsername().startsWith("newuser-"));
        assertEquals("USER", sent.getRole());
    }

    @Test
    void registerThrowsWhenEmailAlreadyExists() {
        RegisterRequest request = validRequest();
        request.setUsername("freeusername");

        UserResponse existing = UserResponse.builder().id(9L).email("new.user@example.com").build();
        when(userClient.getUserByLogin("new.user@example.com")).thenReturn(existing);
        when(userClient.getUserByLogin("freeusername")).thenThrow(notFound());

        UserAlreadyExistsException ex = assertThrows(UserAlreadyExistsException.class,
                () -> authService.register(request));

        assertEquals(ResponseCode.AUTH_DUPLICATE_EMAIL, ex.getCode());
        assertEquals(Set.of("email"), ex.getFields());
        verify(userClient, never()).createUser(any());
    }

    @Test
    void registerThrowsWithBothFieldsWhenEmailAndUsernameTaken() {
        RegisterRequest request = validRequest();
        request.setUsername("takenname");

        UserResponse existing = UserResponse.builder().id(9L).build();
        when(userClient.getUserByLogin(anyString())).thenReturn(existing);

        UserAlreadyExistsException ex = assertThrows(UserAlreadyExistsException.class,
                () -> authService.register(request));

        assertEquals(ResponseCode.AUTH_DUPLICATE_BOTH, ex.getCode());
        assertEquals(Set.of("email", "username"), ex.getFields());
        verify(userClient, never()).createUser(any());
    }

    private static FeignException.NotFound notFound() {
        Request req = Request.create(Request.HttpMethod.GET, "/internal/users/lookup",
                Map.of(), null, StandardCharsets.UTF_8, new RequestTemplate());
        return new FeignException.NotFound("not found", req, null, null);
    }
}
