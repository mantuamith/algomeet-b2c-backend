package com.algomeet.authservice.util;

import java.util.Locale;
import java.util.UUID;

public final class UsernameGenerator {

    private UsernameGenerator() {}

    /** Derives a username from an email's local-part plus a short random suffix. */
    public static String fromEmail(String email) {
        String local = email.substring(0, Math.max(email.indexOf('@'), 0))
                .replaceAll("[^a-zA-Z0-9]", "");
        if (local.isBlank()) {
            local = "user";
        }
        String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 6);
        return (local + "-" + suffix).toLowerCase(Locale.ROOT);
    }
}
