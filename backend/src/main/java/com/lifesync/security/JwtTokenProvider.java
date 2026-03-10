package com.lifesync.security;

import io.jsonwebtoken.*;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;
import lombok.extern.slf4j.Slf4j;

import javax.crypto.SecretKey;
import java.time.Duration;
import java.util.Base64;
import java.util.Date;
import java.util.UUID;

@Component
@Slf4j
public class JwtTokenProvider {

    private final SecretKey key;
    private final long      accessMs;
    private final long      refreshMs;
    private final StringRedisTemplate redis;

    JwtTokenProvider(
            @Value("${lifesync.jwt.secret}") String secret,
            @Value("${lifesync.jwt.expiration-ms}") long accessMs,
            @Value("${lifesync.jwt.refresh-expiration-ms}") long refreshMs,
            StringRedisTemplate redis) {
        this.key       = Keys.hmacShaKeyFor(Decoders.BASE64.decode(
                Base64.getEncoder().encodeToString(secret.getBytes())));
        this.accessMs  = accessMs;
        this.refreshMs = refreshMs;
        this.redis     = redis;
    }

    public String generateAccessToken(UUID userId, String email) {
        return buildToken(userId, email, accessMs, "access");
    }

    public String generateRefreshToken(UUID userId, String email) {
        return buildToken(userId, email, refreshMs, "refresh");
    }

    private String buildToken(UUID userId, String email, long ttl, String type) {
        Date now    = new Date();
        Date expiry = new Date(now.getTime() + ttl);
        return Jwts.builder()
                .setSubject(email)
                .claim("userId", userId.toString())
                .claim("type", type)
                .setIssuedAt(now)
                .setExpiration(expiry)
                .signWith(key)
                .compact();
    }

    public Claims parseToken(String token) {
        // Use parser() then build() to support jjwt parser builder API
        return Jwts.parser().setSigningKey(key).build()
            .parseClaimsJws(token).getBody();
    }

    public boolean isBlacklisted(String token) {
        return Boolean.TRUE.equals(redis.hasKey("blacklist:" + token));
    }

    public void blacklist(String token) {
        try {
            Claims claims = parseToken(token);
            long remaining = claims.getExpiration().getTime() - System.currentTimeMillis();
            if (remaining > 0) {
                redis.opsForValue().set("blacklist:" + token, "1", Duration.ofMillis(remaining));
            }
        } catch (JwtException e) {
            log.debug("Attempted to blacklist already-invalid token");
        }
    }

    public UUID extractUserId(String token) {
        return UUID.fromString(parseToken(token).get("userId", String.class));
    }

    public String extractEmail(String token) {
        return parseToken(token).getSubject();
    }
}
