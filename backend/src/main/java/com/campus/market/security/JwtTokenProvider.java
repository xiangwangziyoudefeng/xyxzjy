package com.campus.market.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;
import java.util.UUID;

/**
 * Creates and verifies HMAC-signed access tokens.
 */
@Component
public class JwtTokenProvider {

    private final JwtProperties properties;
    private final SecretKey signingKey;

    public JwtTokenProvider(JwtProperties properties) {
        this.properties = properties;
        this.signingKey = Keys.hmacShaKeyFor(properties.getSecret().getBytes(StandardCharsets.UTF_8));
    }

    public String createToken(UserPrincipal principal) {
        Instant issuedAt = Instant.now();
        Instant expiresAt = issuedAt.plusSeconds(properties.getExpirationSeconds());
        return Jwts.builder()
                .subject(principal.getUsername())
                .claim("uid", principal.getId())
                .claim("role", principal.getRole())
                .claim("type", "access")
                .issuedAt(Date.from(issuedAt))
                .expiration(Date.from(expiresAt))
                .signWith(signingKey)
                .compact();
    }

    public String createRefreshToken(UserPrincipal principal) {
        Instant issuedAt = Instant.now();
        Instant expiresAt = issuedAt.plusSeconds(properties.getRefreshExpirationSeconds());
        return Jwts.builder().id(UUID.randomUUID().toString()).subject(principal.getUsername())
                .claim("uid", principal.getId()).claim("role", principal.getRole()).claim("type", "refresh")
                .issuedAt(Date.from(issuedAt)).expiration(Date.from(expiresAt)).signWith(signingKey).compact();
    }

    public String getUsername(String token) {
        return parseClaims(token).getSubject();
    }

    public boolean isValid(String token) {
        try {
            parseClaims(token);
            return true;
        } catch (JwtException | IllegalArgumentException exception) {
            return false;
        }
    }

    public boolean isAccessToken(String token) {
        try { String type=parseClaims(token).get("type",String.class); return type==null||"access".equals(type); }
        catch (JwtException|IllegalArgumentException exception){return false;}
    }
    public boolean isRefreshToken(String token) {
        try { return "refresh".equals(parseClaims(token).get("type",String.class)); }
        catch (JwtException|IllegalArgumentException exception){return false;}
    }
    public String getTokenId(String token){return parseClaims(token).getId();}

    public long getExpirationSeconds() {
        return properties.getExpirationSeconds();
    }
    public long getRefreshExpirationSeconds(){return properties.getRefreshExpirationSeconds();}

    private Claims parseClaims(String token) {
        return Jwts.parser()
                .verifyWith(signingKey)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }
}
