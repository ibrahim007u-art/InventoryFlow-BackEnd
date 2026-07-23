package com.ibrahim.inventory.security.jwt;

import com.ibrahim.inventory.user.AppUser;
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

    @Value("${app.jwt.secret}")
    private String jwtSecret;

    @Value("${app.jwt.expiration}")
    private Long jwtExpiration;

    public String generateToken(AppUser user) {

        Date now = new Date();
        Date expiryDate =
                new Date(now.getTime() + jwtExpiration);

        return Jwts.builder()
                .subject(user.getEmail())
                .claim("userId", user.getId())
                .claim("name", user.getName())
                .claim("role", user.getRole().name())
                .claim(
                        "tokenVersion",
                        user.getTokenVersion()
                )
                .issuedAt(now)
                .expiration(expiryDate)
                .signWith(getSigningKey())
                .compact();
    }

    public String extractEmail(String token) {
        return extractAllClaims(token).getSubject();
    }

    public Integer extractTokenVersion(String token) {

        Number tokenVersion = extractAllClaims(token)
                .get("tokenVersion", Number.class);

        if (tokenVersion == null) {
            return null;
        }

        return tokenVersion.intValue();
    }

    public boolean isTokenValid(
            String token,
            AppUser user
    ) {
        String tokenEmail = extractEmail(token);

        Integer tokenVersion =
                extractTokenVersion(token);

        return tokenEmail != null
                && tokenEmail.equalsIgnoreCase(user.getEmail())
                && tokenVersion != null
                && tokenVersion.equals(user.getTokenVersion())
                && !isTokenExpired(token);
    }

    public long getExpirationMilliseconds() {
        return jwtExpiration;
    }

    private boolean isTokenExpired(String token) {

        Date expirationDate =
                extractAllClaims(token).getExpiration();

        return expirationDate.before(new Date());
    }

    private Claims extractAllClaims(String token) {

        return Jwts.parser()
                .verifyWith(getSigningKey())
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    private SecretKey getSigningKey() {

        byte[] keyBytes =
                jwtSecret.getBytes(StandardCharsets.UTF_8);

        return Keys.hmacShaKeyFor(keyBytes);
    }
}