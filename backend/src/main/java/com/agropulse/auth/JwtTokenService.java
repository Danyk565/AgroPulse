package com.agropulse.auth;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;
import javax.crypto.SecretKey;
import org.springframework.stereotype.Service;

@Service
public class JwtTokenService {
    private static final long ACCESS_TOKEN_SECONDS = 1800; // 30 min
    private static final long REFRESH_TOKEN_SECONDS = 604800; // 7 days

    private final SecretKey secretKey;

    public JwtTokenService(AuthProperties properties) {
        this.secretKey = Keys.hmacShaKeyFor(padSecret(properties.getJwtSecret()).getBytes(StandardCharsets.UTF_8));
    }

    public String issueAccessToken(String subject) {
        return buildToken(subject, ACCESS_TOKEN_SECONDS);
    }

    public String issueRefreshToken(String subject) {
        return buildToken(subject, REFRESH_TOKEN_SECONDS);
    }

    public String issueToken(String subject) {
        return issueAccessToken(subject);
    }

    public String getSubject(String token) {
        return parseClaims(token).getSubject();
    }

    public boolean isValid(String token) {
        try {
            parseClaims(token);
            return true;
        } catch (JwtException | IllegalArgumentException e) {
            return false;
        }
    }

    private Claims parseClaims(String token) {
        return Jwts.parser()
                .verifyWith(secretKey)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    private String buildToken(String subject, long expirationSeconds) {
        Instant now = Instant.now();
        return Jwts.builder()
                .subject(subject)
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plusSeconds(expirationSeconds)))
                .signWith(secretKey)
                .compact();
    }

    private String padSecret(String value) {
        String secret = value == null ? "change-me-change-me-change-me-change-me" : value;
        if (secret.length() >= 32) {
            return secret;
        }
        return (secret + "________________________________").substring(0, 32);
    }
}
