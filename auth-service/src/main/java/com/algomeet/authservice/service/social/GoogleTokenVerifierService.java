package com.algomeet.authservice.service.social;

import com.algomeet.authservice.dto.SocialIdentity;
import com.algomeet.authservice.exception.InvalidSocialTokenException;
import com.google.api.client.googleapis.auth.oauth2.GoogleIdToken;
import com.google.api.client.googleapis.auth.oauth2.GoogleIdTokenVerifier;
import com.google.api.client.http.javanet.NetHttpTransport;
import com.google.api.client.json.gson.GsonFactory;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.Arrays;
import java.util.List;

@Slf4j
@Service
public class GoogleTokenVerifierService implements GoogleIdTokenVerifierPort {

    private final GoogleIdTokenVerifier verifier;

    public GoogleTokenVerifierService(@Value("${algomeet.oauth.google.client-ids}") String clientIdsCsv) {
        List<String> clientIds = Arrays.stream(clientIdsCsv.split(","))
                .map(String::trim)
                .filter(s -> !s.isBlank())
                .toList();

        this.verifier = new GoogleIdTokenVerifier.Builder(new NetHttpTransport(), GsonFactory.getDefaultInstance())
                .setAudience(clientIds)
                .build();
    }

    @Override
    public SocialIdentity verify(String idToken) {
        try {
            GoogleIdToken token = verifier.verify(idToken);
            if (token == null) {
                throw new InvalidSocialTokenException("Invalid Google ID token");
            }

            GoogleIdToken.Payload payload = token.getPayload();

            return new SocialIdentity(
                    payload.getSubject(),
                    payload.getEmail(),
                    Boolean.TRUE.equals(payload.getEmailVerified()),
                    (String) payload.get("given_name"),
                    (String) payload.get("family_name")
            );

        } catch (InvalidSocialTokenException e) {
            throw e;
        } catch (Exception e) {
            log.warn("Google ID token verification failed: {}", e.toString());
            throw new InvalidSocialTokenException("Google ID token verification failed");
        }
    }
}
