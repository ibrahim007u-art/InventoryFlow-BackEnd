package com.ibrahim.inventory.auth.passwordreset;

import com.ibrahim.inventory.auth.dto.ForgotPasswordRequest;
import com.ibrahim.inventory.auth.dto.ForgotPasswordResponse;
import com.ibrahim.inventory.auth.dto.ResetPasswordRequest;
import com.ibrahim.inventory.common.enums.Role;
import com.ibrahim.inventory.common.enums.ShopStatus;
import com.ibrahim.inventory.common.enums.UserStatus;
import com.ibrahim.inventory.email.EmailService;
import com.ibrahim.inventory.entity.Shop;
import com.ibrahim.inventory.exception.PasswordResetException;
import com.ibrahim.inventory.user.AppUser;
import com.ibrahim.inventory.user.AppUserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.LocalDateTime;
import java.util.HexFormat;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class PasswordResetServiceDemoGuardTest {

    private AppUserRepository
            appUserRepository;

    private PasswordResetTokenRepository
            tokenRepository;

    private PasswordEncoder
            passwordEncoder;

    private EmailService
            emailService;

    private PasswordResetService
            service;

    @BeforeEach
    void setUp() {
        appUserRepository =
                mock(AppUserRepository.class);

        tokenRepository =
                mock(
                        PasswordResetTokenRepository.class
                );

        passwordEncoder =
                mock(PasswordEncoder.class);

        emailService =
                mock(EmailService.class);

        service =
                new PasswordResetService(
                        appUserRepository,
                        tokenRepository,
                        passwordEncoder,
                        emailService
                );
    }

    @Test
    void forgotPasswordShouldReturnGenericResponseWithoutCreatingToken() {
        AppUser user =
                createDemoUser();

        when(
                appUserRepository.findByEmail(
                        user.getEmail()
                )
        ).thenReturn(
                Optional.of(user)
        );

        ForgotPasswordRequest request =
                new ForgotPasswordRequest();

        request.setEmail(
                user.getEmail()
        );

        ForgotPasswordResponse response =
                service.forgotPassword(
                        request
                );

        assertEquals(
                "If the email exists, password reset instructions have been generated.",
                response.getMessage()
        );

        /*
         * A demo account must receive the same generic
         * public response without creating a reset token
         * or attempting email delivery.
         */
        verifyNoInteractions(
                tokenRepository,
                passwordEncoder,
                emailService
        );
    }

    @Test
    void historicalResetTokenShouldNotChangeDemoPassword()
            throws Exception {

        AppUser user =
                createDemoUser();

        String rawToken =
                "historical-demo-reset-token";

        PasswordResetToken resetToken =
                new PasswordResetToken();

        resetToken.setUser(user);

        resetToken.setTokenHash(
                hash(rawToken)
        );

        resetToken.setUsed(false);

        resetToken.setExpiresAt(
                LocalDateTime.now()
                        .plusMinutes(10)
        );

        when(
                tokenRepository.findByTokenHash(
                        hash(rawToken)
                )
        ).thenReturn(
                Optional.of(resetToken)
        );

        ResetPasswordRequest request =
                new ResetPasswordRequest();

        request.setToken(
                rawToken
        );

        request.setNewPassword(
                "NewPassword@123"
        );

        request.setConfirmNewPassword(
                "NewPassword@123"
        );

        assertThrows(
                PasswordResetException.class,
                () ->
                        service.resetPassword(
                                request
                        )
        );

        /*
         * The historic token may be read, but the demo
         * account password must not be compared, encoded,
         * emailed or changed.
         */
        verifyNoInteractions(
                passwordEncoder,
                emailService
        );
    }

    private String hash(
            String rawToken
    ) throws Exception {
        MessageDigest digest =
                MessageDigest.getInstance(
                        "SHA-256"
                );

        return HexFormat.of()
                .formatHex(
                        digest.digest(
                                rawToken.getBytes(
                                        StandardCharsets.UTF_8
                                )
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