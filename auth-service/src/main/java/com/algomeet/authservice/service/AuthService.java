package com.algomeet.authservice.service;

import com.algomeet.authservice.client.SubscriptionClient;
import com.algomeet.authservice.client.UserClient;
import com.algomeet.authservice.dto.AuthResponse;
import com.algomeet.authservice.dto.ChangePasswordRequest;
import com.algomeet.authservice.dto.CreateUserResult;
import com.algomeet.authservice.dto.RegisterRequest;
import com.algomeet.authservice.dto.UserRequest;
import com.algomeet.authservice.dto.UserResponse;
import com.algomeet.authservice.exception.InvalidCurrentPasswordException;
import com.algomeet.authservice.exception.UserAlreadyExistsException;
import com.algomeet.authservice.session.SidCache;
import com.algomeet.authservice.token.RefreshTokenStore;
import com.algomeet.authservice.util.JwtUtil;
import com.algomeet.authservice.util.UsernameGenerator;
import com.algomeet.authservice.enums.ResponseCode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.server.ResponseStatusException;

import java.util.Locale;
import java.util.Map;
import java.util.Set;

@Slf4j
@Service
@AllArgsConstructor
public class AuthService {


    private final UserClient userClient;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;
    private final RefreshTokenStore refreshTokenStore;
    private final ObjectMapper objectMapper; // for mapping user object
    private final SidCache sidCache;
    //private final NotificationService notificationService;
    private final SubscriptionClient subscriptionClient;


    public AuthResponse issueTokensFor(UserResponse user, String deviceId, boolean overrideExisting) {

        // 1) Start/rotate server-side session to get sid
        //    (POST /internal/users/{id}/session?deviceId=...)
        Map<String, String> session = userClient.startSession(user.getId(), deviceId, null);
        String sid = session.get("sid");

        // kill cache so next request re-checks immediately
        sidCache.invalidate(user.getEmail());

        // 2) Optionally revoke all existing refresh tokens for this user (single-device override)
        if (overrideExisting) {
            refreshTokenStore.revokeAllForUser(user.getEmail());
        }

//        Map<String, String> planResponse =
//                subscriptionClient.getUserPlan(user.getId());
//
//        String planCode = planResponse.getOrDefault("planCode", "FREE");

        // 3) Mint tokens WITH sid
        String accessToken  = jwtUtil.generateToken(user, sid);
        String refreshToken = jwtUtil.generateRefreshToken(user, sid);

        // 4) Persist refresh token ↔ user binding
        refreshTokenStore.save(refreshToken, user.getEmail());

        return AuthResponse.success(
                ResponseCode.AUTH_LOGIN_SUCCESS,
                user,
                accessToken,
                refreshToken);
    }

    public AuthResponse issueCompanionTokensFor(UserResponse user, String sid) {

        if (sid == null || sid.isBlank()) {
            return AuthResponse.failure(ResponseCode.AUTH_SESSION_REVOKED);
        }

        String accessToken = jwtUtil.generateToken(user, sid);
        String refreshToken = jwtUtil.generateRefreshToken(user, sid);
        refreshTokenStore.save(refreshToken, user.getEmail());

        return AuthResponse.success(
                ResponseCode.AUTH_LOGIN_SUCCESS,
                user,
                accessToken,
                refreshToken);
    }

    public AuthResponse register(RegisterRequest request) {

        String email = normalize(request.getEmail());
        String username = StringUtils.hasText(request.getUsername())
                ? normalize(request.getUsername())
                : UsernameGenerator.fromEmail(email);

        boolean emailTaken = existsByLogin(email);
        boolean usernameTaken = existsByLogin(username);

        if (emailTaken && usernameTaken) {
            throw new UserAlreadyExistsException("Email and username already exist",
                    Set.of("email", "username"), ResponseCode.AUTH_DUPLICATE_BOTH);
        }
        if (emailTaken) {
            throw new UserAlreadyExistsException("Email already exists",
                    Set.of("email"), ResponseCode.AUTH_DUPLICATE_EMAIL);
        }
        if (usernameTaken) {
            throw new UserAlreadyExistsException("Username already exists",
                    Set.of("username"), ResponseCode.AUTH_DUPLICATE_USERNAME);
        }

        UserRequest userRequest = UserRequest.builder()
                .email(email)
                .username(username)
                .password(passwordEncoder.encode(request.getPassword()))
                .firstName(request.getFirstName())
                .lastName(request.getLastName())
                .role("USER")
                .lang(StringUtils.hasText(request.getLang()) ? request.getLang() : "en")
                .isEmailVerified(false)
                .build();

        CreateUserResult result = userClient.createUser(userRequest);

        if (StringUtils.hasText(request.getDeviceToken())) {
            try {
                userClient.updateDeviceTypeAndToken(
                        result.getUser().getId(), request.getDeviceType().name(), request.getDeviceToken());
            } catch (Exception ex) {
                log.warn("REGISTER: failed to update device token userId={} reason={}",
                        result.getUser().getId(), ex.getMessage());
            }
        }

        AuthResponse tokens = issueTokensFor(result.getUser(), request.getDeviceId(), false);
        if (tokens.isSuccess()) {
            tokens.setCode(ResponseCode.AUTH_REGISTER_SUCCESS.getCode());
            tokens.setMessage(ResponseCode.AUTH_REGISTER_SUCCESS.getMessage());
            tokens.setStatus(ResponseCode.AUTH_REGISTER_SUCCESS.getHttpStatus());
        }
        return tokens;
    }

    private boolean existsByLogin(String login) {
        try {
            return userClient.getUserByLogin(login) != null;
        } catch (feign.FeignException.NotFound nf) {
            return false;
        }
    }

    public AuthResponse validatePassword(String email, String rawPassword) {
        // 0) Basic sanity
        if (email == null || rawPassword == null || email.isBlank() || rawPassword.isBlank()) {
            log.warn("LOGIN: invalid request (blank email/password)");
            return AuthResponse.failure(ResponseCode.AUTH_INVALID_CREDENTIALS);
        }

        try {
            // 1) Lookup user. Treat 'not found' as invalid creds (don’t leak which one failed)
            UserResponse user;
            try {

                String key = normalize(email);

                user = userClient.getUserByLogin(key);
                if (user == null || user.getPassword() == null) {
                    return AuthResponse.failure(ResponseCode.AUTH_INVALID_CREDENTIALS);
                }
            } catch (feign.FeignException.NotFound nf) {
                log.warn("LOGIN: user not found email={}", maskEmail(email));
                return AuthResponse.failure(ResponseCode.AUTH_INVALID_CREDENTIALS);
            }

            // 2) Verify password
            if (!passwordEncoder.matches(rawPassword, user.getPassword())) {
                log.warn("LOGIN: bad credentials email={}", maskEmail(email));
                return AuthResponse.failure(ResponseCode.AUTH_INVALID_CREDENTIALS);
            }

            return AuthResponse.success(ResponseCode.AUTH_LOGIN_SUCCESS, user, null, null);


        } catch (feign.FeignException fe) {
            // External call failed (4xx/5xx). Don’t leak details to client.
            log.error("LOGIN: upstream error for email={}, status={}, msg={}",
                    maskEmail(email), fe.status(), safeMsg(fe));
            return AuthResponse.failure(ResponseCode.AUTH_LOGIN_FAILED);

        } catch (Exception e) {
            log.error("LOGIN: unexpected error email={}, err={}", maskEmail(email), e.toString());
            return AuthResponse.failure(ResponseCode.AUTH_LOGIN_FAILED);

        }
    }

    public void changePassword(String login, ChangePasswordRequest req) {
        if (req.getCurrentPassword().equals(req.getNewPassword())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "New password must be different from current password");
        }

        UserResponse user = userClient.getUserByLogin(normalize(login));

        if (user == null || user.getPassword() == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found");
        }

        if (!passwordEncoder.matches(req.getCurrentPassword(), user.getPassword())) {
            throw new InvalidCurrentPasswordException("Current password is incorrect");
        }

        String hash = passwordEncoder.encode(req.getNewPassword());
        userClient.updatePassword(user.getId(), hash);
    }


    public void deleteUser(String token) {
        String email = jwtUtil.extractEmail(token);
        refreshTokenStore.clearAllForEmail(email);//Clear all refresh Tokens
        userClient.deleteUserByEmail(email);
    }
    private static String normalize(String s) {
        return s == null ? "" : s.trim().toLowerCase(Locale.ROOT);
    }

    //TODO: automatically log out from all devices by clearing their refresh tokens

    public AuthResponse refreshAccessToken(String refreshToken) {

        // 1) structural checks
        if (!jwtUtil.isTokenValid(refreshToken) || !jwtUtil.isRefreshToken(refreshToken)) {
            return AuthResponse.failure(ResponseCode.AUTH_INVALID_REFRESH_TOKEN);
        }

        // 2) pull identity
        String email = jwtUtil.extractEmail(refreshToken);
        String sidFromRt = jwtUtil.extractSid(refreshToken);
        if (email == null || sidFromRt == null) {
            return AuthResponse.failure(ResponseCode.AUTH_INVALID_REFRESH_TOKEN);
        }

        // 3) load user
        UserResponse user = userClient.getUserByLogin(email);
        if (user == null) {
            return AuthResponse.failure(ResponseCode.AUTH_LOGIN_FAILED);
        }
        // 4) compare with server-authoritative SID
        String currentSid = sidCache.getCurrentSid(email); // your existing cache
        if (currentSid == null || !currentSid.equals(sidFromRt)) {
            // either revoked or another login rotated SID
            return AuthResponse.failure(ResponseCode.AUTH_SESSION_REVOKED);
        }
        //Map<String, String> planResponse =
                //subscriptionClient.getUserPlan(user.getId());

        //String latestPlan = planResponse.getOrDefault("planCode", "FREE");

        // 5) issue new ACCESS token with SAME sid; optionally extend/rotate refresh here
        String newAccess = jwtUtil.generateToken(user, currentSid);
        // You can choose to reuse the same RT (until it nears expiry) or rotate it every time:
        String newRefresh = jwtUtil.generateRefreshToken(user, currentSid);

        return AuthResponse.success(ResponseCode.AUTH_REFRESH_SUCCESS, user, newAccess, newRefresh);
    }

    public void updatePassword(Long userId, String rawPassword) {
        String hash = passwordEncoder.encode(rawPassword); // keep same encoder used elsewhere
        userClient.updatePassword(userId, hash);
    }


    private String maskEmail(String email) {
        if (email == null) return "null";
        int at = email.indexOf('@');
        if (at <= 1) return "***";
        return email.charAt(0) + "***" + email.substring(at);
    }

    private String safeMsg(Throwable t) {
        String m = t.getMessage();
        return (m == null || m.length() > 200) ? t.getClass().getSimpleName() : m;
    }

}
