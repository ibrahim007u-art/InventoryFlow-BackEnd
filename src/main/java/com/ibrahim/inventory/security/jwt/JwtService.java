package com.ibrahim.inventory.security.jwt;

import com.ibrahim.inventory.entity.Shop;
import com.ibrahim.inventory.security.demo.DemoAccountPolicy;
import com.ibrahim.inventory.user.AppUser;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;
import java.util.UUID;

@Service
public class JwtService {

    private static final long
            REQUIRED_DEMO_EXPIRATION_MILLISECONDS =
            45L * 60L * 1000L;

    private static final String
            DEMO_SESSION_TYPE =
            "DEMO";

    @Value("${app.jwt.secret}")
    private String jwtSecret;

    @Value("${app.jwt.expiration}")
    private Long jwtExpiration;

    @Value(
            "${app.demo.session-duration-ms:2700000}"
    )
    private Long demoSessionExpiration;

    /**
     * Existing normal customer token generation.
     *
     * The configured standard access-token duration is
     * preserved.
     */
    public String generateToken(
            AppUser user
    ) {
        validateTokenUser(user);

        long expirationMilliseconds =
                requirePositiveExpiration(
                        jwtExpiration,
                        "JWT expiration"
                );

        Date issuedAt =
                new Date();

        Date expiresAt =
                new Date(
                        issuedAt.getTime()
                                + expirationMilliseconds
                );

        return Jwts.builder()
                .subject(user.getEmail())
                .claim(
                        "userId",
                        user.getId()
                )
                .claim(
                        "name",
                        user.getName()
                )
                .claim(
                        "role",
                        user.getRole().name()
                )
                .claim(
                        "tokenVersion",
                        user.getTokenVersion()
                )
                .issuedAt(issuedAt)
                .expiration(expiresAt)
                .signWith(getSigningKey())
                .compact();
    }

    /**
     * Creates an access-token-only public demo JWT.
     *
     * Security contract:
     * - exactly 45 minutes;
     * - marked as DEMO;
     * - contains authoritative demo Shop identity;
     * - contains a unique JWT ID;
     * - is never paired with a refresh token.
     */
    public IssuedDemoToken generateDemoToken(
            AppUser user
    ) {
        validateTokenUser(user);
        validateDemoUser(user);

        long expirationMilliseconds =
                requireDemoExpiration();

        Instant issuedAt =
                Instant.now();

        Instant expiresAt =
                issuedAt.plusMillis(
                        expirationMilliseconds
                );

        Shop shop =
                user.getShop();

        String token =
                Jwts.builder()
                        .id(
                                UUID.randomUUID()
                                        .toString()
                        )
                        .subject(
                                user.getEmail()
                        )
                        .claim(
                                "userId",
                                user.getId()
                        )
                        .claim(
                                "name",
                                user.getName()
                        )
                        .claim(
                                "role",
                                user.getRole()
                                        .name()
                        )
                        .claim(
                                "tokenVersion",
                                user.getTokenVersion()
                        )
                        .claim(
                                "sessionType",
                                DEMO_SESSION_TYPE
                        )
                        .claim(
                                "demo",
                                true
                        )
                        .claim(
                                "readOnly",
                                true
                        )
                        .claim(
                                "refreshable",
                                false
                        )
                        .claim(
                                "shopId",
                                shop.getId()
                        )
                        .claim(
                                "shopCode",
                                shop.getDemoCode()
                        )
                        .issuedAt(
                                Date.from(issuedAt)
                        )
                        .expiration(
                                Date.from(expiresAt)
                        )
                        .signWith(
                                getSigningKey()
                        )
                        .compact();

        return new IssuedDemoToken(
                token,
                expirationMilliseconds,
                issuedAt,
                expiresAt
        );
    }

    public String extractEmail(
            String token
    ) {
        return extractAllClaims(token)
                .getSubject();
    }

    public Integer extractTokenVersion(
            String token
    ) {
        Number tokenVersion =
                extractAllClaims(token)
                        .get(
                                "tokenVersion",
                                Number.class
                        );

        if (tokenVersion == null) {
            return null;
        }

        return tokenVersion.intValue();
    }

    public String extractSessionType(
            String token
    ) {
        return extractAllClaims(token)
                .get(
                        "sessionType",
                        String.class
                );
    }

    public Boolean extractDemo(
            String token
    ) {
        return extractAllClaims(token)
                .get(
                        "demo",
                        Boolean.class
                );
    }

    public Long extractShopId(
            String token
    ) {
        Number shopId =
                extractAllClaims(token)
                        .get(
                                "shopId",
                                Number.class
                        );

        return shopId == null
                ? null
                : shopId.longValue();
    }

    public String extractShopCode(
            String token
    ) {
        return extractAllClaims(token)
                .get(
                        "shopCode",
                        String.class
                );
    }

    public boolean isTokenValid(
            String token,
            AppUser user
    ) {
        if (token == null
                || token.isBlank()
                || user == null) {

            return false;
        }

        Claims claims =
                extractAllClaims(token);

        String tokenEmail =
                claims.getSubject();

        Number tokenVersionClaim =
                claims.get(
                        "tokenVersion",
                        Number.class
                );

        if (tokenVersionClaim == null
                || user.getTokenVersion() == null) {

            return false;
        }

        Integer tokenVersion =
                tokenVersionClaim.intValue();

        return tokenEmail != null
                && user.getEmail() != null
                && tokenEmail.equalsIgnoreCase(
                user.getEmail()
        )
                && tokenVersion.equals(
                user.getTokenVersion()
        )
                && !isTokenExpired(claims);
    }

    public long getExpirationMilliseconds() {
        return requirePositiveExpiration(
                jwtExpiration,
                "JWT expiration"
        );
    }

    public long
    getDemoExpirationMilliseconds() {
        return requireDemoExpiration();
    }

    private void validateTokenUser(
            AppUser user
    ) {
        if (user == null) {
            throw new IllegalArgumentException(
                    "JWT user is required"
            );
        }

        if (user.getId() == null) {
            throw new IllegalArgumentException(
                    "JWT user ID is required"
            );
        }

        if (user.getEmail() == null
                || user.getEmail().isBlank()) {

            throw new IllegalArgumentException(
                    "JWT user email is required"
            );
        }

        if (user.getName() == null
                || user.getName().isBlank()) {

            throw new IllegalArgumentException(
                    "JWT user name is required"
            );
        }

        if (user.getRole() == null) {
            throw new IllegalArgumentException(
                    "JWT user role is required"
            );
        }

        if (user.getTokenVersion() == null
                || user.getTokenVersion() < 0) {

            throw new IllegalArgumentException(
                    "JWT token version is invalid"
            );
        }
    }

    private void validateDemoUser(
            AppUser user
    ) {
        if (!DemoAccountPolicy
                .isDemoAccount(user)) {

            throw new IllegalArgumentException(
                    "Demo JWT requires an approved demo account"
            );
        }

        if (!user.isDemo()) {
            throw new IllegalArgumentException(
                    "Demo JWT user marker is missing"
            );
        }

        Shop shop =
                user.getShop();

        if (shop == null
                || shop.getId() == null
                || !shop.isDemo()
                || shop.getDemoCode() == null
                || shop.getDemoCode().isBlank()) {

            throw new IllegalArgumentException(
                    "Demo JWT Shop configuration is invalid"
            );
        }
    }

    private long requireDemoExpiration() {
        long configuredExpiration =
                requirePositiveExpiration(
                        demoSessionExpiration,
                        "Demo JWT expiration"
                );

        if (configuredExpiration
                != REQUIRED_DEMO_EXPIRATION_MILLISECONDS) {

            throw new IllegalStateException(
                    "Public demo session duration must remain exactly 45 minutes"
            );
        }

        return configuredExpiration;
    }

    private long requirePositiveExpiration(
            Long value,
            String propertyName
    ) {
        if (value == null
                || value <= 0) {

            throw new IllegalStateException(
                    propertyName
                            + " must be greater than zero"
            );
        }

        return value;
    }

    private boolean isTokenExpired(
            Claims claims
    ) {
        Date expirationDate =
                claims.getExpiration();

        return expirationDate == null
                || !expirationDate.after(
                new Date()
        );
    }

    private Claims extractAllClaims(
            String token
    ) {
        return Jwts.parser()
                .verifyWith(
                        getSigningKey()
                )
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    private SecretKey getSigningKey() {
        if (jwtSecret == null
                || jwtSecret.isBlank()) {

            throw new IllegalStateException(
                    "JWT secret is required"
            );
        }

        byte[] keyBytes =
                jwtSecret.getBytes(
                        StandardCharsets.UTF_8
                );

        return Keys.hmacShaKeyFor(
                keyBytes
        );
    }

    public record IssuedDemoToken(

            String token,

            long expiresInMilliseconds,

            Instant issuedAt,

            Instant expiresAt
    ) {
    }
}