package com.algomeet.userservice.config;

import org.springframework.core.convert.converter.Converter;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;

import java.util.Collection;
import java.util.List;

public class RoleClaimConverter implements Converter<Jwt, Collection<GrantedAuthority>> {

    @Override
    public Collection<GrantedAuthority> convert(Jwt jwt) {

        // This must match JwtUtil in auth-service
        String role = jwt.getClaimAsString("role");

        if (role == null) {
            return List.of();
        }

        // Spring expects ROLE_ prefix
        return List.of(new SimpleGrantedAuthority("ROLE_" + role));
    }
}
