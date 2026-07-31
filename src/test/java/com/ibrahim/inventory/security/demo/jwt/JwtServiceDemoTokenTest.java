package com.ibrahim.inventory.security.jwt;

import com.ibrahim.inventory.common.enums.Role;
import com.ibrahim.inventory.common.enums.ShopStatus;
import com.ibrahim.inventory.common.enums.UserStatus;
import com.ibrahim.inventory.entity.Shop;
import com.ibrahim.inventory.user.AppUser;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Duration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JwtServiceDemoTokenTest {

    private JwtService jwtService;

    @BeforeEach
    void setUp() {
        jwtService =
                new JwtService();

        ReflectionTestUtils.setField(
                jwtService,
                "jwtSecret",
                "1234567890123456789012345678901234567890123456789012345678901234"
        );

        ReflectionTestUtils.setField(
                jwtService,
                "jwtExpiration",
                3_600_000L
        );

        ReflectionTestUtils.setField(
                jwtService,
                "demoSessionExpiration",
                2_700_000L
        );
    }

    @Test
    void shouldIssueExactlyFortyFiveMinuteDemoToken() {
        AppUser user =
                createDemoUser();

        JwtService.IssuedDemoToken
                issuedToken =
                jwtService.generateDemoToken(
                        user
                );

        assertEquals(
                2_700_000L,
                issuedToken
                        .expiresInMilliseconds()
        );

        assertEquals(
                2_700L,
                Duration.between(
                        issuedToken.issuedAt(),
                        issuedToken.expiresAt()
                ).getSeconds()
        );

        assertEquals(
                user.getEmail(),
                jwtService.extractEmail(
                        issuedToken.token()
                )
        );

        assertEquals(
                "DEMO",
                jwtService.extractSessionType(
                        issuedToken.token()
                )
        );

        assertEquals(
                Boolean.TRUE,
                jwtService.extractDemo(
                        issuedToken.token()
                )
        );

        assertEquals(
                9L,
                jwtService.extractShopId(
                        issuedToken.token()
                )
        );

        assertEquals(
                "NOVA_RETAIL",
                jwtService.extractShopCode(
                        issuedToken.token()
                )
        );

        assertTrue(
                jwtService.isTokenValid(
                        issuedToken.token(),
                        user
                )
        );
    }

    @Test
    void shouldRejectNormalAccountForDemoToken() {
        AppUser user =
                createDemoUser();

        user.setDemo(false);
        user.getShop().setDemo(false);
        user.getShop().setDemoCode(null);

        assertThrows(
                IllegalArgumentException.class,
                () ->
                        jwtService
                                .generateDemoToken(
                                        user
                                )
        );
    }

    @Test
    void shouldRejectDurationOtherThanFortyFiveMinutes() {
        ReflectionTestUtils.setField(
                jwtService,
                "demoSessionExpiration",
                3_600_000L
        );

        assertThrows(
                IllegalStateException.class,
                () ->
                        jwtService
                                .generateDemoToken(
                                        createDemoUser()
                                )
        );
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
                "Nova Retail Mart Demo Admin"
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