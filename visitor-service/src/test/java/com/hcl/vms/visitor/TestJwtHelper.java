package com.hcl.vms.visitor;

import com.hcl.vms.core.enums.UserRole;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;

public final class TestJwtHelper {

    private static final String TEST_SECRET = "test-only-synthetic-jwt-signing-key-32bytes-minimum-2026";
    private static final SecretKey KEY = Keys.hmacShaKeyFor(TEST_SECRET.getBytes(StandardCharsets.UTF_8));

    private TestJwtHelper() {
    }

    public static String bearerToken(long userId, String email, UserRole role) {
        Instant now = Instant.now();
        String jwt = Jwts.builder()
                .issuer("vms-auth-service")
                .subject(email)
                .claim("uid", userId)
                .claim("role", role.name())
                .claim("name", role.getDisplayName())
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plusSeconds(900)))
                .signWith(KEY)
                .compact();
        return "Bearer " + jwt;
    }

    public static String adminBearer() {
        return bearerToken(1L, "admin@vms.local", UserRole.ADMIN);
    }

    public static String securityBearer() {
        return bearerToken(2L, "security@vms.local", UserRole.SECURITY);
    }

    public static String hostBearer() {
        return bearerToken(3L, "host@vms.local", UserRole.HOST);
    }

    public static String visitorBearer() {
        return bearerToken(4L, "visitor@vms.local", UserRole.VISITOR);
    }
}
