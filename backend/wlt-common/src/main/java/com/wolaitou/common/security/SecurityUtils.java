package com.wolaitou.common.security;

import org.springframework.security.oauth2.jwt.Jwt;

import java.util.List;

public final class SecurityUtils {

    private SecurityUtils() {
    }

    public static Long userId(Jwt jwt) {
        return Long.valueOf(jwt.getSubject());
    }

    public static String username(Jwt jwt) {
        String username = jwt.getClaimAsString("username");
        return username != null ? username : jwt.getSubject();
    }

    public static List<String> roles(Jwt jwt) {
        List<String> roles = jwt.getClaimAsStringList("roles");
        return roles == null ? List.of() : roles;
    }
}
