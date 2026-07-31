package com.ibrahim.inventory.service;

import com.ibrahim.inventory.common.enums.Role;
import com.ibrahim.inventory.common.enums.ShopStatus;
import com.ibrahim.inventory.common.enums.UserStatus;
import com.ibrahim.inventory.entity.Shop;
import com.ibrahim.inventory.exception.InvalidCredentialsException;
import com.ibrahim.inventory.exception.TenantAccessException;
import com.ibrahim.inventory.security.service.AuthenticationPolicyService;
import com.ibrahim.inventory.user.AppUser;
import com.ibrahim.inventory.user.AppUserRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CurrentShopServiceTest {

    private static final Long SHOP_ID = 9L;

    private static final Long USER_ID = 44L;

    private static final String USER_EMAIL =
            "tenant.user@example.com";

    @Mock
    private AppUserRepository appUserRepository;

    @Mock
    private AuthenticationPolicyService
            authenticationPolicyService;

    @InjectMocks
    private CurrentShopService currentShopService;

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @ParameterizedTest
    @EnumSource(
            value = Role.class,
            names = {
                    "OWNER",
                    "ADMIN",
                    "STAFF"
            }
    )
    void requireCurrentContext_returnsUserAndShop_forSupportedTenantRole(
            Role role
    ) {
        Shop shop =
                createShop(SHOP_ID);

        AppUser user =
                createUser(
                        role,
                        shop
                );

        authenticateAs(
                "  TENANT.USER@EXAMPLE.COM  "
        );

        when(
                appUserRepository
                        .findWithShopByEmail(
                                USER_EMAIL
                        )
        ).thenReturn(
                Optional.of(user)
        );

        CurrentShopService.CurrentShopContext context =
                currentShopService
                        .requireCurrentContext();

        assertSame(
                user,
                context.user()
        );

        assertSame(
                shop,
                context.shop()
        );

        verify(
                appUserRepository
        ).findWithShopByEmail(
                USER_EMAIL
        );

        verify(
                authenticationPolicyService
        ).validateUserAndShop(
                user
        );
    }

    @Test
    void convenienceMethods_returnAuthoritativeTenantValues() {
        Shop shop =
                createShop(SHOP_ID);

        AppUser user =
                createUser(
                        Role.OWNER,
                        shop
                );

        authenticateAs(USER_EMAIL);

        when(
                appUserRepository
                        .findWithShopByEmail(
                                USER_EMAIL
                        )
        ).thenReturn(
                Optional.of(user)
        );

        AppUser resolvedUser =
                currentShopService
                        .requireCurrentUser();

        Shop resolvedShop =
                currentShopService
                        .requireCurrentShop();

        Long resolvedShopId =
                currentShopService
                        .requireCurrentShopId();

        assertSame(
                user,
                resolvedUser
        );

        assertSame(
                shop,
                resolvedShop
        );

        assertEquals(
                SHOP_ID,
                resolvedShopId
        );

        verify(
                appUserRepository,
                times(3)
        ).findWithShopByEmail(
                USER_EMAIL
        );

        verify(
                authenticationPolicyService,
                times(3)
        ).validateUserAndShop(
                user
        );
    }

    @Test
    void requireCurrentContext_rejectsMissingAuthentication() {
        SecurityContextHolder.clearContext();

        TenantAccessException exception =
                assertThrows(
                        TenantAccessException.class,
                        () -> currentShopService
                                .requireCurrentContext()
                );

        assertEquals(
                HttpStatus.UNAUTHORIZED,
                exception.getStatus()
        );

        assertEquals(
                "Authentication is required",
                exception.getMessage()
        );

        verifyNoInteractions(
                appUserRepository,
                authenticationPolicyService
        );
    }

    @Test
    void requireCurrentContext_rejectsAnonymousAuthentication() {
        AnonymousAuthenticationToken authentication =
                new AnonymousAuthenticationToken(
                        "inventoryflow-test-key",
                        "anonymousUser",
                        List.of(
                                new SimpleGrantedAuthority(
                                        "ROLE_ANONYMOUS"
                                )
                        )
                );

        SecurityContextHolder
                .getContext()
                .setAuthentication(
                        authentication
                );

        TenantAccessException exception =
                assertThrows(
                        TenantAccessException.class,
                        () -> currentShopService
                                .requireCurrentContext()
                );

        assertEquals(
                HttpStatus.UNAUTHORIZED,
                exception.getStatus()
        );

        assertEquals(
                "Authentication is required",
                exception.getMessage()
        );

        verifyNoInteractions(
                appUserRepository,
                authenticationPolicyService
        );
    }

    @Test
    void requireCurrentContext_rejectsUnknownAuthenticatedUser() {
        authenticateAs(
                "  UNKNOWN.USER@EXAMPLE.COM  "
        );

        when(
                appUserRepository
                        .findWithShopByEmail(
                                "unknown.user@example.com"
                        )
        ).thenReturn(
                Optional.empty()
        );

        TenantAccessException exception =
                assertThrows(
                        TenantAccessException.class,
                        () -> currentShopService
                                .requireCurrentContext()
                );

        assertEquals(
                HttpStatus.UNAUTHORIZED,
                exception.getStatus()
        );

        assertEquals(
                "Authenticated user could not be resolved",
                exception.getMessage()
        );

        verify(
                appUserRepository
        ).findWithShopByEmail(
                "unknown.user@example.com"
        );

        verifyNoInteractions(
                authenticationPolicyService
        );
    }

    @Test
    void requireCurrentContext_convertsPolicyRejectionToUnauthorized() {
        Shop shop =
                createShop(SHOP_ID);

        AppUser user =
                createUser(
                        Role.ADMIN,
                        shop
                );

        authenticateAs(USER_EMAIL);

        when(
                appUserRepository
                        .findWithShopByEmail(
                                USER_EMAIL
                        )
        ).thenReturn(
                Optional.of(user)
        );

        doThrow(
                new InvalidCredentialsException(
                        "Invalid email or password"
                )
        ).when(
                authenticationPolicyService
        ).validateUserAndShop(
                user
        );

        TenantAccessException exception =
                assertThrows(
                        TenantAccessException.class,
                        () -> currentShopService
                                .requireCurrentContext()
                );

        assertEquals(
                HttpStatus.UNAUTHORIZED,
                exception.getStatus()
        );

        assertEquals(
                "Authenticated account is not permitted "
                        + "to access Shop resources",
                exception.getMessage()
        );

        verify(
                authenticationPolicyService
        ).validateUserAndShop(
                user
        );
    }

    @Test
    void requireCurrentContext_rejectsPlatformAdmin() {
        AppUser platformAdmin =
                createUser(
                        Role.PLATFORM_ADMIN,
                        null
                );

        authenticateAs(USER_EMAIL);

        when(
                appUserRepository
                        .findWithShopByEmail(
                                USER_EMAIL
                        )
        ).thenReturn(
                Optional.of(platformAdmin)
        );

        TenantAccessException exception =
                assertThrows(
                        TenantAccessException.class,
                        () -> currentShopService
                                .requireCurrentContext()
                );

        assertEquals(
                HttpStatus.FORBIDDEN,
                exception.getStatus()
        );

        assertEquals(
                "PLATFORM_ADMIN cannot access "
                        + "Shop-owned resources",
                exception.getMessage()
        );

        verify(
                authenticationPolicyService
        ).validateUserAndShop(
                platformAdmin
        );
    }

    @Test
    void requireCurrentContext_rejectsTenantUserWithoutShop() {
        AppUser user =
                createUser(
                        Role.OWNER,
                        null
                );

        authenticateAs(USER_EMAIL);

        when(
                appUserRepository
                        .findWithShopByEmail(
                                USER_EMAIL
                        )
        ).thenReturn(
                Optional.of(user)
        );

        TenantAccessException exception =
                assertThrows(
                        TenantAccessException.class,
                        () -> currentShopService
                                .requireCurrentContext()
                );

        assertEquals(
                HttpStatus.FORBIDDEN,
                exception.getStatus()
        );

        assertEquals(
                "Authenticated user is not assigned "
                        + "to a valid Shop",
                exception.getMessage()
        );

        verify(
                authenticationPolicyService
        ).validateUserAndShop(
                user
        );
    }

    @Test
    void requireCurrentContext_rejectsShopWithoutId() {
        Shop shopWithoutId =
                createShop(null);

        AppUser user =
                createUser(
                        Role.STAFF,
                        shopWithoutId
                );

        authenticateAs(USER_EMAIL);

        when(
                appUserRepository
                        .findWithShopByEmail(
                                USER_EMAIL
                        )
        ).thenReturn(
                Optional.of(user)
        );

        TenantAccessException exception =
                assertThrows(
                        TenantAccessException.class,
                        () -> currentShopService
                                .requireCurrentContext()
                );

        assertEquals(
                HttpStatus.FORBIDDEN,
                exception.getStatus()
        );

        assertEquals(
                "Authenticated user is not assigned "
                        + "to a valid Shop",
                exception.getMessage()
        );

        verify(
                authenticationPolicyService
        ).validateUserAndShop(
                user
        );
    }

    private void authenticateAs(
            String principal
    ) {
        UsernamePasswordAuthenticationToken authentication =
                new UsernamePasswordAuthenticationToken(
                        principal,
                        null,
                        List.of(
                                new SimpleGrantedAuthority(
                                        "ROLE_USER"
                                )
                        )
                );

        SecurityContextHolder
                .getContext()
                .setAuthentication(
                        authentication
                );
    }

    private Shop createShop(
            Long shopId
    ) {
        Shop shop =
                new Shop();

        shop.setId(shopId);
        shop.setName(
                "InventoryFlow Test Shop"
        );
        shop.setStatus(
                ShopStatus.ACTIVE
        );

        return shop;
    }

    private AppUser createUser(
            Role role,
            Shop shop
    ) {
        AppUser user =
                new AppUser();

        user.setId(USER_ID);
        user.setName(
                "Tenant Test User"
        );
        user.setEmail(USER_EMAIL);
        user.setPassword(
                "encoded-password"
        );
        user.setRole(role);
        user.setStatus(
                UserStatus.ACTIVE
        );
        user.setShop(shop);
        user.setTokenVersion(0);
        user.setFailedLoginAttempts(0);

        return user;
    }
}