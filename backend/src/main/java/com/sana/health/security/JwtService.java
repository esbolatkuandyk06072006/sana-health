package com.sana.health.security;

import com.sana.health.entity.User;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Date;
import java.util.Map;

@Service
public class JwtService {

    public static final String SCOPE_ACCESS = "ACCESS";
    public static final String SCOPE_2FA_PENDING = "2FA_PENDING";
    public static final long TWO_FACTOR_TEMP_EXPIRATION_MS = 5 * 60 * 1000L;

    private final SecretKey signingKey;
    private final long expirationMs;

    public JwtService(
        @Value("${app.jwt.secret}") String secret,
        @Value("${app.jwt.expiration-ms:86400000}") long expirationMs
    ) {
        this.signingKey = deriveKey(secret);
        this.expirationMs = expirationMs;
    }

    private SecretKey deriveKey(String secret) {
        try {
            byte[] hash = MessageDigest.getInstance("SHA-256")
                .digest(secret.getBytes(StandardCharsets.UTF_8));
            return Keys.hmacShaKeyFor(hash);
        } catch (Exception e) {
            throw new IllegalStateException("Failed to initialize JWT signing key", e);
        }
    }

    public String generateToken(User user) {
        Date now = new Date();
        Date expiry = new Date(now.getTime() + expirationMs);
        return Jwts.builder()
            .subject(user.getEmail())
            .claims(Map.of(
                "uid", user.getId(),
                "role", user.getRole().name(),
                "name", user.getFullName(),
                "scope", SCOPE_ACCESS
            ))
            .issuedAt(now)
            .expiration(expiry)
            .signWith(signingKey)
            .compact();
    }

    public String generateTempTwoFactorToken(User user) {
        Date now = new Date();
        Date expiry = new Date(now.getTime() + TWO_FACTOR_TEMP_EXPIRATION_MS);
        return Jwts.builder()
            .subject(user.getEmail())
            .claims(Map.of(
                "uid", user.getId(),
                "role", user.getRole().name(),
                "scope", SCOPE_2FA_PENDING
            ))
            .issuedAt(now)
            .expiration(expiry)
            .signWith(signingKey)
            .compact();
    }

    public String extractEmail(String token) {
        return parseClaims(token).getSubject();
    }

    public String extractRole(String token) {
        return parseClaims(token).get("role", String.class);
    }

    public String extractScope(String token) {
        return parseClaims(token).get("scope", String.class);
    }

    public boolean isTokenValid(String token, String expectedEmail) {
        return isAccessTokenValid(token, expectedEmail);
    }

    public boolean isAccessTokenValid(String token, String expectedEmail) {
        try {
            Claims claims = parseClaims(token);
            String scope = claims.get("scope", String.class);
            if (SCOPE_2FA_PENDING.equals(scope)) {
                return false;
            }
            return claims.getSubject().equalsIgnoreCase(expectedEmail)
                && claims.getExpiration().after(new Date());
        } catch (Exception e) {
            return false;
        }
    }

    public boolean isTempTwoFactorTokenValid(String token) {
        try {
            Claims claims = parseClaims(token);
            String scope = claims.get("scope", String.class);
            return SCOPE_2FA_PENDING.equals(scope)
                && claims.getSubject() != null
                && claims.getExpiration().after(new Date());
        } catch (Exception e) {
            return false;
        }
    }

    public long getExpirationMs() {
        return expirationMs;
    }

    private Claims parseClaims(String token) {
        return Jwts.parser()
            .verifyWith(signingKey)
            .build()
            .parseSignedClaims(token)
            .getPayload();
    }
}
