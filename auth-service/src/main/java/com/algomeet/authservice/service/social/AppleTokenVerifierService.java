package com.algomeet.authservice.service.social;

import com.algomeet.authservice.dto.SocialIdentity;
import com.algomeet.authservice.exception.InvalidSocialTokenException;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.jwk.source.JWKSource;
import com.nimbusds.jose.jwk.source.RemoteJWKSet;
import com.nimbusds.jose.proc.JWSKeySelector;
import com.nimbusds.jose.proc.JWSVerificationKeySelector;
import com.nimbusds.jose.proc.SecurityContext;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.proc.ConfigurableJWTProcessor;
import com.nimbusds.jwt.proc.DefaultJWTProcessor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.net.URL;
import java.util.Date;

@Slf4j
@Service
public class AppleTokenVerifierService implements AppleIdTokenVerifierPort {

    private static final String APPLE_ISSUER = "https://appleid.apple.com";
    private static final String APPLE_JWKS_URL = "https://appleid.apple.com/auth/keys";

    private final ConfigurableJWTProcessor<SecurityContext> jwtProcessor;
    private final String expectedAudience;

    public AppleTokenVerifierService(@Value("${algomeet.oauth.apple.client-id}") String clientId) throws Exception {
        this.expectedAudience = clientId;

        JWKSource<SecurityContext> keySource = new RemoteJWKSet<>(new URL(APPLE_JWKS_URL));
        JWSKeySelector<SecurityContext> keySelector =
                new JWSVerificationKeySelector<>(JWSAlgorithm.RS256, keySource);

        DefaultJWTProcessor<SecurityContext> processor = new DefaultJWTProcessor<>();
        processor.setJWSKeySelector(keySelector);
        this.jwtProcessor = processor;
    }

    @Override
    public SocialIdentity verify(String identityToken, String firstNameHint, String lastNameHint) {
        try {
            JWTClaimsSet claims = jwtProcessor.process(identityToken, null);

            if (!APPLE_ISSUER.equals(claims.getIssuer())) {
                throw new InvalidSocialTokenException("Unexpected Apple token issuer");
            }
            if (claims.getAudience() == null || !claims.getAudience().contains(expectedAudience)) {
                throw new InvalidSocialTokenException("Unexpected Apple token audience");
            }
            if (claims.getExpirationTime() == null || claims.getExpirationTime().before(new Date())) {
                throw new InvalidSocialTokenException("Apple token expired");
            }

            Boolean emailVerified = parseBoolean(claims.getClaim("email_verified"));

            return new SocialIdentity(
                    claims.getSubject(),
                    claims.getStringClaim("email"),
                    Boolean.TRUE.equals(emailVerified),
                    firstNameHint,
                    lastNameHint
            );

        } catch (InvalidSocialTokenException e) {
            throw e;
        } catch (Exception e) {
            log.warn("Apple identity token verification failed: {}", e.toString());
            throw new InvalidSocialTokenException("Apple identity token verification failed");
        }
    }

    private Boolean parseBoolean(Object value) {
        if (value instanceof Boolean b) return b;
        if (value instanceof String s) return Boolean.valueOf(s);
        return null;
    }
}
