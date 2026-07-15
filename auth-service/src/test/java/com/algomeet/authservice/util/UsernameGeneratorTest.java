package com.algomeet.authservice.util;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class UsernameGeneratorTest {

    @Test
    void derivesLowercaseUsernameFromEmailLocalPart() {
        String username = UsernameGenerator.fromEmail("Jane.Doe@example.com");

        assertTrue(username.startsWith("janedoe-"));
        assertEquals(username, username.toLowerCase());
    }

    @Test
    void stripsNonAlphanumericCharactersFromLocalPart() {
        String username = UsernameGenerator.fromEmail("john+test.99@example.com");

        assertTrue(username.startsWith("johntest99-"));
    }

    @Test
    void fallsBackToGenericPrefixWhenLocalPartIsEmpty() {
        String username = UsernameGenerator.fromEmail("@example.com");

        assertTrue(username.startsWith("user-"));
    }

    @Test
    void generatesDifferentSuffixesOnEachCall() {
        String first = UsernameGenerator.fromEmail("same@example.com");
        String second = UsernameGenerator.fromEmail("same@example.com");

        assertNotEquals(first, second);
    }
}
