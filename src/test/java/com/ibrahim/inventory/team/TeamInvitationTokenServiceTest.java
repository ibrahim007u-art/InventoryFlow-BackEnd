package com.ibrahim.inventory.team;

import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TeamInvitationTokenServiceTest {

    private final TeamInvitationTokenService tokenService =
            new TeamInvitationTokenService(72);

    @Test
    void generateTokenShouldCreateSecureTokenHashAndExpiry() {

        LocalDateTime beforeGeneration =
                LocalDateTime.now();

        TeamInvitationTokenService.GeneratedInvitationToken
                generatedToken =
                tokenService.generateToken();

        assertNotNull(
                generatedToken.rawToken()
        );

        assertFalse(
                generatedToken.rawToken().isBlank()
        );

        assertNotNull(
                generatedToken.tokenHash()
        );

        assertEquals(
                64,
                generatedToken.tokenHash().length()
        );

        assertEquals(
                generatedToken.tokenHash(),
                tokenService.hashToken(
                        generatedToken.rawToken()
                )
        );

        assertTrue(
                generatedToken.expiresAt()
                        .isAfter(beforeGeneration)
        );
    }

    @Test
    void eachGeneratedTokenShouldBeDifferent() {

        TeamInvitationTokenService.GeneratedInvitationToken
                first =
                tokenService.generateToken();

        TeamInvitationTokenService.GeneratedInvitationToken
                second =
                tokenService.generateToken();

        assertNotEquals(
                first.rawToken(),
                second.rawToken()
        );

        assertNotEquals(
                first.tokenHash(),
                second.tokenHash()
        );
    }

    @Test
    void sameRawTokenShouldAlwaysProduceSameHash() {

        String rawToken =
                "inventoryflow-test-token";

        String firstHash =
                tokenService.hashToken(rawToken);

        String secondHash =
                tokenService.hashToken(rawToken);

        assertEquals(
                firstHash,
                secondHash
        );
    }
}