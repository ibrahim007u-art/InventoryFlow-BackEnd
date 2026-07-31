package com.ibrahim.inventory.demo.auth;

import com.ibrahim.inventory.common.enums.Role;
import com.ibrahim.inventory.common.enums.ShopStatus;
import com.ibrahim.inventory.common.enums.UserStatus;
import com.ibrahim.inventory.entity.Shop;
import com.ibrahim.inventory.exception.InvalidRequestException;
import com.ibrahim.inventory.repository.ShopRepository;
import com.ibrahim.inventory.security.jwt.JwtService;
import com.ibrahim.inventory.security.service.AuthenticationPolicyService;
import com.ibrahim.inventory.user.AppUser;
import com.ibrahim.inventory.user.AppUserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class DemoSessionServiceTest {

    private ShopRepository shopRepository;

    private AppUserRepository
            appUserRepository;

    private AuthenticationPolicyService
            authenticationPolicyService;

    private JwtService jwtService;

    private DemoSessionService service;

    @BeforeEach
    void setUp() {
        shopRepository =
                mock(ShopRepository.class);

        appUserRepository =
                mock(AppUserRepository.class);

        authenticationPolicyService =
                mock(
                        AuthenticationPolicyService.class
                );

        jwtService =
                mock(JwtService.class);

        service =
                new DemoSessionService(
                        shopRepository,
                        appUserRepository,
                        authenticationPolicyService,
                        jwtService
                );

        ReflectionTestUtils.setField(
                service,
                "demoEnabled",
                true
        );
    }

    @Test
    void shouldCreateFortyFiveMinuteReadOnlySession() {
        Shop shop =
                createDemoShop();

        AppUser admin =
                createDemoUser(
                        shop,
                        Role.ADMIN
                );

        Instant issuedAt =
                Instant.parse(
                        "2026-07-29T10:00:00Z"
                );

        Instant expiresAt =
                issuedAt.plusSeconds(
                        45L * 60L
                );

        when(
                shopRepository
                        .findByDemoCodeAndDemoTrue(
                                "NOVA_RETAIL"
                        )
        ).thenReturn(
                Optional.of(shop)
        );

        when(
                appUserRepository
                        .findApprovedDemoAccounts(
                                9L,
                                Role.ADMIN
                        )
        ).thenReturn(
                List.of(admin)
        );

        when(
                jwtService.generateDemoToken(
                        admin
                )
        ).thenReturn(
                new JwtService.IssuedDemoToken(
                        "safe-test-token",
                        2_700_000L,
                        issuedAt,
                        expiresAt
                )
        );

        DemoSessionResponse response =
                service.createSession(
                        new DemoSessionRequest(
                                "nova_retail",
                                "admin"
                        )
                );

        assertEquals(
                "safe-test-token",
                response.accessToken()
        );

        assertEquals(
                "Bearer",
                response.tokenType()
        );

        assertEquals(
                "DEMO",
                response.sessionType()
        );

        assertEquals(
                2_700_000L,
                response
                        .expiresInMilliseconds()
        );

        assertEquals(
                Role.ADMIN.name(),
                response.role()
        );

        assertEquals(
                9L,
                response.shopId()
        );

        assertEquals(
                "NOVA_RETAIL",
                response.shopCode()
        );

        assertTrue(response.demo());
        assertTrue(response.readOnly());
        assertFalse(response.refreshable());

        verify(
                authenticationPolicyService
        ).validateUserAndShop(admin);
    }

    @Test
    void shouldRejectWhenDemoFeatureIsDisabled() {
        ReflectionTestUtils.setField(
                service,
                "demoEnabled",
                false
        );

        assertThrows(
                DemoSessionUnavailableException.class,
                () ->
                        service.createSession(
                                new DemoSessionRequest(
                                        "NOVA_RETAIL",
                                        "ADMIN"
                                )
                        )
        );

        verifyNoInteractions(
                shopRepository,
                appUserRepository,
                authenticationPolicyService,
                jwtService
        );
    }

    @Test
    void shouldRejectPlatformAdminRole() {
        InvalidRequestException exception =
                assertThrows(
                        InvalidRequestException.class,
                        () ->
                                service.createSession(
                                        new DemoSessionRequest(
                                                "NOVA_RETAIL",
                                                "PLATFORM_ADMIN"
                                        )
                                )
                );

        assertEquals(
                "Unsupported demo role",
                exception.getMessage()
        );

        verifyNoInteractions(
                shopRepository,
                appUserRepository,
                authenticationPolicyService,
                jwtService
        );
    }

    @Test
    void shouldRejectUnsupportedShopCode() {
        InvalidRequestException exception =
                assertThrows(
                        InvalidRequestException.class,
                        () ->
                                service.createSession(
                                        new DemoSessionRequest(
                                                "UNKNOWN_SHOP",
                                                "ADMIN"
                                        )
                                )
                );

        assertEquals(
                "Unsupported demo Shop selection",
                exception.getMessage()
        );

        verifyNoInteractions(
                shopRepository,
                appUserRepository,
                authenticationPolicyService,
                jwtService
        );
    }

    @Test
    void shouldFailClosedForDuplicateDemoAccounts() {
        Shop shop =
                createDemoShop();

        AppUser first =
                createDemoUser(
                        shop,
                        Role.ADMIN
                );

        AppUser second =
                createDemoUser(
                        shop,
                        Role.ADMIN
                );

        second.setId(46L);

        when(
                shopRepository
                        .findByDemoCodeAndDemoTrue(
                                "NOVA_RETAIL"
                        )
        ).thenReturn(
                Optional.of(shop)
        );

        when(
                appUserRepository
                        .findApprovedDemoAccounts(
                                9L,
                                Role.ADMIN
                        )
        ).thenReturn(
                List.of(
                        first,
                        second
                )
        );

        assertThrows(
                DemoSessionUnavailableException.class,
                () ->
                        service.createSession(
                                new DemoSessionRequest(
                                        "NOVA_RETAIL",
                                        "ADMIN"
                                )
                        )
        );

        verifyNoInteractions(
                authenticationPolicyService,
                jwtService
        );
    }

    @Test
    void shouldFailClosedForInconsistentAccount() {
        Shop shop =
                createDemoShop();

        AppUser user =
                createDemoUser(
                        shop,
                        Role.ADMIN
                );

        user.setDemo(false);

        when(
                shopRepository
                        .findByDemoCodeAndDemoTrue(
                                "NOVA_RETAIL"
                        )
        ).thenReturn(
                Optional.of(shop)
        );

        when(
                appUserRepository
                        .findApprovedDemoAccounts(
                                9L,
                                Role.ADMIN
                        )
        ).thenReturn(
                List.of(user)
        );

        assertThrows(
                DemoSessionUnavailableException.class,
                () ->
                        service.createSession(
                                new DemoSessionRequest(
                                        "NOVA_RETAIL",
                                        "ADMIN"
                                )
                        )
        );

        verifyNoInteractions(
                authenticationPolicyService,
                jwtService
        );
    }

    private Shop createDemoShop() {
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

        return shop;
    }

    private AppUser createDemoUser(
            Shop shop,
            Role role
    ) {
        AppUser user =
                new AppUser();

        user.setId(45L);
        user.setName(
                "Nova Retail Mart Demo Admin"
        );
        user.setEmail(
                "nova.admin@demo.inventoryflow.invalid"
        );
        user.setPassword(
                "internal-hash"
        );
        user.setRole(role);
        user.setStatus(
                UserStatus.ACTIVE
        );
        user.setShop(shop);
        user.setDemo(true);
        user.setTokenVersion(0);
        user.setFailedLoginAttempts(0);
        user.setLockedUntil(null);

        return user;
    }
}