package com.wolaitou.auth.service;

import com.wolaitou.auth.dto.UserAccount;
import com.wolaitou.auth.dto.AuthResponse;
import com.wolaitou.auth.dto.AuthUser;
import com.wolaitou.common.security.JwtProperties;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;

@Service
public class TokenService {

    private final JwtEncoder jwtEncoder;
    private final JwtProperties properties;

    public TokenService(JwtEncoder jwtEncoder, JwtProperties properties) {
        this.jwtEncoder = jwtEncoder;
        this.properties = properties;
    }

    public AuthResponse issue(UserAccount account) {
        Instant now = Instant.now();
        List<String> roles = account.roles() == null ? List.of("ROLE_USER") : account.roles();

        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(properties.getIssuer())
                .subject(String.valueOf(account.id()))
                .issuedAt(now)
                .expiresAt(now.plus(properties.getTtl()))
                .claim("username", account.username())
                .claim("roles", roles)
                .build();

        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
        String token = jwtEncoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();

        AuthUser user = new AuthUser(
                account.id(),
                account.username(),
                account.email(),
                account.phone(),
                account.avatar(),
                roles
        );
        return new AuthResponse(token, "Bearer", properties.getTtl().toSeconds(), user);
    }
}
