package com.algomeet.authservice.util;

import io.jsonwebtoken.security.Keys;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Base64;

public class TestJwt {
    public static void main(String[] args) {
        String secret = "SpyAlrgM9GIpslf2s2sXtufL08finCbtbrkzRS8Ea2A=";

//        SecretKey key = Keys.hmacShaKeyFor(Base64.getDecoder().decode(secret));
//
//        byte[] keyBytes = key.getEncoded();
//        System.out.println(java.util.Arrays.toString(keyBytes));
        // Decode Base64
        byte[] decodedBytes = Base64.getDecoder().decode(secret);

        // Convert to UTF-8 string
        String utf8String = new String(decodedBytes, StandardCharsets.UTF_8);

        System.out.println(utf8String);
    }
}
