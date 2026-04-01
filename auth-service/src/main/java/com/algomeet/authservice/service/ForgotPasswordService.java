package com.algomeet.authservice.service;

import com.algomeet.authservice.client.UserClient;
import com.algomeet.authservice.dto.ForgotPasswordInitResponse;
import com.algomeet.authservice.dto.ForgotPasswordInitRequest;
import com.algomeet.authservice.dto.ForgotPasswordQuestionResponse;
import com.algomeet.authservice.dto.ForgotPasswordResetRequest;
import com.algomeet.authservice.dto.ForgotPasswordVerifyRequest;
import com.algomeet.authservice.dto.ForgotPasswordVerifyResponse;
import com.algomeet.authservice.dto.UserResponse;
import com.algomeet.authservice.exception.ResetTicketExpiredException;
import com.algomeet.authservice.exception.ResetTicketInvalidException;
import com.algomeet.authservice.token.ForgotPasswordResetTicketStore;
import com.algomeet.authservice.util.SecurityQuestionSha256Util;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.io.UnsupportedEncodingException;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.util.List;
import java.util.Locale;

import static org.springframework.http.HttpStatus.BAD_REQUEST;

@Slf4j
@Service
@RequiredArgsConstructor
public class ForgotPasswordService {

    private final UserClient userClient;
    private final PasswordEncoder passwordEncoder;
    private final ForgotPasswordResetTicketStore ticketStore;
    private final UserSecurityQuestionService userSecurityQuestionService;

    public ForgotPasswordInitResponse init(ForgotPasswordInitRequest request) {
        UserResponse user = findUser(request.getLogin());
        if (user == null || user.getUserKey() == null) {
            log.info("FORGOT:init ignored for login={}", mask(request.getLogin()));
            return ForgotPasswordInitResponse.builder()
                    .questions(List.of())
                    .build();
        }

        List<ForgotPasswordQuestionResponse> questions =
                userSecurityQuestionService.getByUserProfileId(user.getUserKey()).stream()
                        .map(q -> ForgotPasswordQuestionResponse.builder()
                                .securityQuestionId(q.getSecurityQuestionId())
                                .question(q.getQuestion())
                                .build())
                        .toList();

        return ForgotPasswordInitResponse.builder()
                .questions(questions)
                .build();
    }

    public ForgotPasswordVerifyResponse verify(ForgotPasswordVerifyRequest request) {
        UserResponse user = findUser(request.getLogin());
        if (user == null || user.getUserKey() == null) {
            throw new ResponseStatusException(BAD_REQUEST, "Invalid security question answer");
        }

        var saved = userSecurityQuestionService.getByUserProfileIdAndQuestionId(
                user.getUserKey(),
                request.getSecurityQuestionId());

        if (saved == null) {
            throw new ResponseStatusException(BAD_REQUEST, "Invalid security question answer");
        }

        if (!isValidAnswer(saved.getAnswer(), request.getAnswer())) {
            throw new ResponseStatusException(BAD_REQUEST, "Invalid security question answer");
        }

        String ticketId = ticketStore.create(normalize(request.getLogin()));
        return ForgotPasswordVerifyResponse.builder()
                .ticketId(ticketId)
                .build();
    }

    public void reset(ForgotPasswordResetRequest request) {
        ForgotPasswordResetTicketStore.ResetTicketEntry ticket = ticketStore.get(request.getTicketId());
        if (ticket == null) {
            throw new ResetTicketInvalidException("Invalid reset ticket");
        }

        if (ticket.getExpiresAt() != null && ticket.getExpiresAt().isBefore(Instant.now())) {
            ticketStore.remove(request.getTicketId());
            throw new ResetTicketExpiredException("Reset ticket expired");
        }

        UserResponse user = findUser(ticket.getLogin());
        if (user == null) {
            throw new ResetTicketInvalidException("Invalid reset ticket");
        }

        String hash = passwordEncoder.encode(request.getNewPassword());
        userClient.updatePassword(user.getId(), hash);
        userClient.activateAfterReset(user.getId());
        ticketStore.remove(request.getTicketId());
    }

    private UserResponse findUser(String login) {
        try {
            return userClient.getUserByLogin(normalize(login));
        } catch (Exception ex) {
            log.warn("FORGOT:user lookup failed login={} err={}", mask(login), ex.toString());
            return null;
        }
    }

    private String normalize(String login) {
        return login == null ? "" : login.trim().toLowerCase(Locale.ROOT);
    }

    private boolean isValidAnswer(String expectedAnswer, String rawAnswer) {
        if (expectedAnswer == null || rawAnswer == null) {
            return false;
        }
        try {
            if (SecurityQuestionSha256Util.isValidSha256Format(expectedAnswer)) {
                return SecurityQuestionSha256Util.verifyAnswer(rawAnswer, expectedAnswer);
            }
            return expectedAnswer.equalsIgnoreCase(rawAnswer.trim());
        } catch (NoSuchAlgorithmException | UnsupportedEncodingException ex) {
            throw new IllegalStateException("Failed to verify security question answer", ex);
        }
    }

    private String mask(String value) {
        return value == null ? "null" : value.replaceAll("(^.).*(@.*$)", "$1***$2");
    }
}
