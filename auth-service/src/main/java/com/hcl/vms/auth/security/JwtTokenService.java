package com.hcl.vms.auth.security;

import com.hcl.vms.core.enums.UserRole;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.util.Date;
import java.util.HexFormat;

/**
 * Signs and verifies HMAC-SHA256 JWT access tokens and hashes opaque refresh tokens.
 */
@Service
public class JwtTokenService {

    private static final int MIN_SECRET_BYTES = 32;

    private final SecretKey signingKey;
    private final JwtProperties properties;

    public JwtTokenService(JwtProperties properties) {
        if (properties.secret() == null || properties.secret().getBytes(StandardCharsets.UTF_8).length < MIN_SECRET_BYTES) {
            throw new IllegalStateException(
                    "JWT secret (JWT_SECRET / vms.jwt.secret) must be configured with at least 32 bytes");
        }
        this.properties = properties;
        this.signingKey = Keys.hmacShaKeyFor(properties.secret().getBytes(StandardCharsets.UTF_8));
    }

    public String generateAccessToken(VmsUserPrincipal principal) {
        Instant now = Instant.now();
        Instant expiry = now.plusMillis(properties.accessExpirationMs());
        return Jwts.builder()
                .issuer(properties.issuer())
                .subject(principal.getEmail())
                .claim("uid", principal.getUserId())
                .claim("role", principal.getRole().name())
                .claim("name", principal.getFullName())
                .issuedAt(Date.from(now))
                .expiration(Date.from(expiry))
                .signWith(signingKey)
                .compact();
    }

    public Claims parseAndValidate(String token) {
        return Jwts.parser()
                .verifyWith(signingKey)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    public VmsUserPrincipal toPrincipal(Claims claims) {
        Long userId = claims.get("uid", Number.class).longValue();
        UserRole role = UserRole.valueOf(claims.get("role", String.class));
        String fullName = claims.get("name", String.class);
        return new VmsUserPrincipal(userId, fullName, claims.getSubject(), "", role, true);
    }

    public String sha256Hex(String rawToken) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hashed = digest.digest(rawToken.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hashed);
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 unavailable", ex);
        }
    }

    public long getAccessExpirationSeconds() {
        return properties.accessExpirationMs() / 1000L;
    }

    public long getRefreshExpirationMs() {
        return properties.refreshExpirationMs();
    }
}
