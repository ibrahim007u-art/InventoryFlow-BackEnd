package com.ibrahim.inventory.team;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.HexFormat;

@Service
public class TeamInvitationTokenService {

    /**
     * 32 random bytes provide a strong,
     * unpredictable invitation token.
     */
    private static final int TOKEN_BYTE_LENGTH = 32;

    private final SecureRandom secureRandom;

    private final long expirationHours;

    public TeamInvitationTokenService(
            @Value(
                    "${app.team-invitation.expiration-hours:72}"
            )
            long expirationHours
    ) {
        if (expirationHours <= 0) {
            throw new IllegalArgumentException(
                    "Team invitation expiration hours must be greater than zero"
            );
        }

        this.secureRandom =
                new SecureRandom();

        this.expirationHours =
                expirationHours;
    }

    /**
     * Generates:
     *
     * 1. A raw URL-safe invitation token.
     * 2. The SHA-256 hash stored in MySQL.
     * 3. The invitation expiry timestamp.
     *
     * The raw token must never be saved in the database
     * or written to application logs.
     */
    public GeneratedInvitationToken generateToken() {

        String rawToken =
                generateSecureRawToken();

        String tokenHash =
                hashToken(rawToken);

        LocalDateTime expiresAt =
                LocalDateTime.now()
                        .plusHours(
                                expirationHours
                        );

        return new GeneratedInvitationToken(
                rawToken,
                tokenHash,
                expiresAt
        );
    }

    /**
     * Converts a raw token received from an invitation
     * URL into the SHA-256 value used for database lookup.
     */
    public String hashToken(
            String rawToken
    ) {
        if (rawToken == null
                || rawToken.isBlank()) {

            throw new IllegalArgumentException(
                    "Team invitation token is required"
            );
        }

        try {
            MessageDigest digest =
                    MessageDigest.getInstance(
                            "SHA-256"
                    );

            byte[] hashBytes =
                    digest.digest(
                            rawToken.trim()
                                    .getBytes(
                                            StandardCharsets.UTF_8
                                    )
                    );

            return HexFormat.of()
                    .formatHex(hashBytes);

        } catch (Exception exception) {
            throw new IllegalStateException(
                    "Could not process team invitation token",
                    exception
            );
        }
    }

    public long getExpirationHours() {
        return expirationHours;
    }

    private String generateSecureRawToken() {

        byte[] randomBytes =
                new byte[TOKEN_BYTE_LENGTH];

        secureRandom.nextBytes(
                randomBytes
        );

        return Base64.getUrlEncoder()
                .withoutPadding()
                .encodeToString(
                        randomBytes
                );
    }

    /**
     * The raw token is temporary and is used only while
     * creating the email invitation link.
     *
     * The tokenHash is stored in team_invitations.
     */
    public record GeneratedInvitationToken(

            String rawToken,

            String tokenHash,

            LocalDateTime expiresAt
    ) {
    }
}