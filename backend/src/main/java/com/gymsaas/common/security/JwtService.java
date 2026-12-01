package com.gymsaas.common.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;

@Service
public class JwtService {

    private final SecretKey key;
    private final long expireMinutes;

    public JwtService(@Value("${gym.jwt.secret}") String secret,
                      @Value("${gym.jwt.expire-minutes:120}") long expireMinutes) {
        this.key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        this.expireMinutes = expireMinutes;
    }

    public String createToken(AuthPrincipal principal) {
        Date now = new Date();
        Date expire = new Date(now.getTime() + expireMinutes * 60_000);
        return Jwts.builder()
                .subject(String.valueOf(principal.id()))
                .claim("typ", principal.type())
                .claim("tid", principal.tenantId())
                .claim("tcode", principal.tenantCode())
                .claim("name", principal.name())
                .claim("role", principal.role())
                .claim("storeId", principal.storeId())
                .issuedAt(now)
                .expiration(expire)
                .signWith(key)
                .compact();
    }

    public AuthPrincipal parse(String token) {
        Claims claims = Jwts.parser().verifyWith(key).build()
                .parseSignedClaims(token).getPayload();
        Long tenantId = claims.get("tid") == null ? null : ((Number) claims.get("tid")).longValue();
        Long storeId = claims.get("storeId") == null ? null : ((Number) claims.get("storeId")).longValue();
        return new AuthPrincipal(
                Long.valueOf(claims.getSubject()),
                claims.get("typ", String.class),
                tenantId,
                claims.get("tcode", String.class),
                claims.get("name", String.class),
                claims.get("role", String.class),
                storeId
        );
    }

    public long getExpireSeconds() {
        return expireMinutes * 60;
    }
}
