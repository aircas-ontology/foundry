package com.aircas.ptr.foundry.ontology.utils;

import com.aircas.ptr.foundry.ontology.config.JwtProperties;
import com.aircas.ptr.foundry.ontology.model.dto.UserContextDTO;
import com.aircas.ptr.foundry.ontology.model.po.User;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.Date;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JwtUtilTest {

    private static final String SECRET = "0123456789abcdef0123456789abcdef";

    @Test
    void passwordChangeInvalidatesTokenWithoutChangingConfiguredLifetime() {
        JwtProperties properties = properties();
        JwtUtil jwtUtil = new JwtUtil(properties);
        long before = System.currentTimeMillis();
        User user = User.builder().id(7).username("alice").password("old-hash").build();

        String token = jwtUtil.generateTokens(UserContextDTO.builder()
                .userId(7).username("alice").build(), user).getAccessToken();

        assertTrue(jwtUtil.validateAccessToken(token));
        UserContextDTO context = jwtUtil.parseUserContext(token);
        assertTrue(jwtUtil.matchesCurrentUser(context, user));
        assertFalse(jwtUtil.matchesCurrentUser(context, user.setPassword("new-hash")));
        String rawToken = token.substring("Bearer ".length());
        Date expiration = Jwts.parser().verifyWith(Keys.hmacShaKeyFor(SECRET.getBytes(StandardCharsets.UTF_8)))
                .build().parseSignedClaims(rawToken).getPayload().getExpiration();
        long configuredLifetime = 365L * 24 * 60 * 60 * 1000;
        // JWT 时间戳按秒保存，允许不足一秒的舍入差。
        assertTrue(expiration.getTime() >= before + configuredLifetime - 1_000);
        assertTrue(expiration.getTime() <= System.currentTimeMillis() + configuredLifetime);
    }

    @Test
    void rejectsLegacyTokenWithoutCredentialProof() {
        JwtUtil jwtUtil = new JwtUtil(properties());
        String legacyToken = "Bearer " + Jwts.builder()
                .claim("userId", 7)
                .claim("username", "alice")
                .claim("tokenType", "access")
                .expiration(new Date(System.currentTimeMillis() + 60_000))
                .signWith(Keys.hmacShaKeyFor(SECRET.getBytes(StandardCharsets.UTF_8)), Jwts.SIG.HS256)
                .compact();

        assertTrue(jwtUtil.validateAccessToken(legacyToken));
        UserContextDTO context = jwtUtil.parseUserContext(legacyToken);
        assertNull(context.getCredentialProof());
        assertFalse(jwtUtil.matchesCurrentUser(context,
                User.builder().id(7).username("alice").password("current-hash").build()));
    }

    private JwtProperties properties() {
        JwtProperties properties = new JwtProperties();
        properties.setSecret(SECRET);
        properties.setAccessTokenExpireDays(365);
        return properties;
    }
}
