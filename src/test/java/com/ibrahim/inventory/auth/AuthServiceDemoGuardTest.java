package com.ibrahim.inventory.auth;

import com.ibrahim.inventory.auth.dto.LoginRequest;
import com.ibrahim.inventory.auth.refresh.RefreshTokenService;
import com.ibrahim.inventory.common.enums.Role;
import com.ibrahim.inventory.common.enums.ShopStatus;
import com.ibrahim.inventory.common.enums.UserStatus;
import com.ibrahim.inventory.entity.Shop;
import com.ibrahim.inventory.exception.InvalidCredentialsException;
import com.ibrahim.inventory.security.jwt.JwtService;
import com.ibrahim.inventory.security.service.AuthenticationPolicyService;
import com.ibrahim.inventory.security.service.LoginAttemptService;
import com.ibrahim.inventory.user.AppUser;
import com.ibrahim.inventory.user.AppUserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class AuthServiceDemoGuardTest {

    @Test
    void normalPasswordLoginShouldRejectDemoAccountBeforePasswordCheck() {
        AppUserRepository repository =
                mock(AppUserRepository.class);

        PasswordEncoder passwordEncoder =
                mock(PasswordEncoder.class);

        JwtService jwtService =
                mock(JwtService.class);

        AuthenticationPolicyService policy =
                mock(
                        AuthenticationPolicyService.class
                );

        LoginAttemptService attempts =
                mock(LoginAttemptService.class);

        RefreshTokenService refreshTokens =
                mock(RefreshTokenService.class);

        AuthService service =
                new AuthService(
                        repository,
                        passwordEncoder,
                        jwtService,
                        policy,
                        attempts,
                        refreshTokens
                );

        AppUser demoUser =
                createDemoUser();

        when(
                repository.findWithShopByEmail(
                        demoUser.getEmail()
                )
        ).thenReturn(
                Optional.of(demoUser)
        );

        when(
                policy.invalidCredentials()
        ).thenReturn(
                new InvalidCredentialsException(
                        "Invalid email or password"
                )
        );

        LoginRequest request =
                new LoginRequest();

        request.setEmail(
                demoUser.getEmail()
        );

        request.setPassword(
                "unknown-password"
        );

        assertThrows(
                InvalidCredentialsException.class,
                () ->
                        service.login(
                                request,
                                "test-agent",
                                "127.0.0.1"
                        )
        );

        verify(policy)
                .validateUserAndShop(
                        demoUser
                );

        verifyNoInteractions(
                passwordEncoder,
                attempts,
                jwtService,
                refreshTokens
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
        user.setFailedLoginAttempts(0);

        return user;
    }
}