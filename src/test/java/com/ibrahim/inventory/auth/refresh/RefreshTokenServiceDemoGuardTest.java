package com.ibrahim.inventory.auth.refresh;

import com.ibrahim.inventory.common.enums.Role;
import com.ibrahim.inventory.common.enums.ShopStatus;
import com.ibrahim.inventory.common.enums.UserStatus;
import com.ibrahim.inventory.entity.Shop;
import com.ibrahim.inventory.exception.RefreshTokenException;
import com.ibrahim.inventory.security.service.AuthenticationPolicyService;
import com.ibrahim.inventory.user.AppUser;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.LocalDateTime;
import java.util.HexFormat;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class RefreshTokenServiceDemoGuardTest {

    private RefreshSessionRepository
            repository;

    private AuthenticationPolicyService
            authenticationPolicyService;

    private RefreshTokenService service;

    @BeforeEach
    void setUp() {
        repository =
                mock(
                        RefreshSessionRepository.class
                );

        authenticationPolicyService =
                mock(
                        AuthenticationPolicyService.class
                );

        service =
                new RefreshTokenService(
                        repository,
                        authenticationPolicyService
                );
    }

    @Test
    void shouldNotIssueRefreshTokenForDemoUser() {
        assertThrows(
                RefreshTokenException.class,
                () ->
                        service.issueRefreshToken(
                                createDemoUser(),
                                "test-agent",
                                "127.0.0.1"
                        )
        );

        verifyNoInteractions(
                repository,
                authenticationPolicyService
        );
    }

    @Test
    void shouldNotRotateHistoricalDemoRefreshSession()
            throws Exception {

        String rawToken =
                "historical-demo-refresh-token";

        RefreshSession session =
                new RefreshSession();

        session.setUser(
                createDemoUser()
        );

        session.setExpiresAt(
                LocalDateTime.now()
                        .plusHours(1)
        );

        session.setRevokedAt(null);

        when(
                repository.findByTokenHash(
                        hash(rawToken)
                )
        ).thenReturn(
                Optional.of(session)
        );

        assertThrows(
                RefreshTokenException.class,
                () ->
                        service.rotateRefreshToken(
                                rawToken,
                                "test-agent",
                                "127.0.0.1"
                        )
        );

        verify(repository)
                .findByTokenHash(
                        hash(rawToken)
                );

        verify(repository, never())
                .save(any());

        verifyNoInteractions(
                authenticationPolicyService
        );
    }

    private String hash(
            String rawToken
    ) throws Exception {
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
    }

    private AppUser createDemoUser() {
        Shop shop =
                new Shop();

        shop.setId(9L);
        shop.setName(
                "Nova Retail Mart"
        );
        shop.setStatus(
                ShopStatus.ACTIVE
        );
        shop.setDemo(true);
        shop.setDemoCode(
                "NOVA_RETAIL"
        );

        AppUser user =
                new AppUser();

        user.setId(45L);
        user.setName(
                "Nova Demo Admin"
        );
        user.setEmail(
                "nova.admin@demo.inventoryflow.invalid"
        );
        user.setPassword(
                "internal-hash"
        );
        user.setRole(
                Role.ADMIN
        );
        user.setStatus(
                UserStatus.ACTIVE
        );
        user.setShop(shop);
        user.setDemo(true);
        user.setTokenVersion(0);

        return user;
    }
}