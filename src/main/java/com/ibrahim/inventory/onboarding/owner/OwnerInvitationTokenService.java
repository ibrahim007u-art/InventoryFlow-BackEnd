package com.ibrahim.inventory.onboarding.owner;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.HexFormat;

@Service
public class OwnerInvitationTokenService {

    private final SecureRandom secureRandom =
            new SecureRandom();

    @Value("${app.owner-invitation.expiration-hours:24}")
    private long expirationHours;

    /**
     * Creates a cryptographically secure raw token,
     * its SHA-256 hash, and expiration timestamp.
     */
    public GeneratedInvitationToken generateToken() {

        byte[] randomBytes =
                new byte[32];

        secureRandom.nextBytes(
                randomBytes
        );

        String rawToken =
                Base64.getUrlEncoder()
                        .withoutPadding()
                        .encodeToString(randomBytes);

        String tokenHash =
                hashToken(rawToken);

        LocalDateTime expiresAt =
                LocalDateTime.now()
                        .plusHours(expirationHours);

        return new GeneratedInvitationToken(
                rawToken,
                tokenHash,
                expiresAt
        );
    }

    /**
     * Hashes a raw invitation token for secure
     * database lookup.
     */
    public String hashToken(
            String rawToken
    ) {
        if (rawToken == null
                || rawToken.isBlank()) {

            throw new IllegalArgumentException(
                    "Invitation token is required"
            );
        }

        try {
            MessageDigest digest =
                    MessageDigest.getInstance(
                            "SHA-256"
                    );

            byte[] hash =
                    digest.digest(
                            rawToken.getBytes(
                                    StandardCharsets.UTF_8
                            )
                    );

            return HexFormat.of()
                    .formatHex(hash);

        } catch (Exception exception) {
            throw new IllegalStateException(
                    "Could not process owner invitation token",
                    exception
            );
        }
    }

    public long getExpirationHours() {
        return expirationHours;
    }

    public record GeneratedInvitationToken(

            String rawToken,

            String tokenHash,

            LocalDateTime expiresAt
    ) {
    }
}