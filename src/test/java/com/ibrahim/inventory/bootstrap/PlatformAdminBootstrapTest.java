package com.ibrahim.inventory.bootstrap;

import com.ibrahim.inventory.common.enums.Role;
import com.ibrahim.inventory.common.enums.UserStatus;
import com.ibrahim.inventory.user.AppUser;
import com.ibrahim.inventory.user.AppUserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.boot.ApplicationArguments;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class PlatformAdminBootstrapTest {

    private AppUserRepository
            appUserRepository;

    private PasswordEncoder
            passwordEncoder;

    private ApplicationArguments
            applicationArguments;

    private PlatformAdminBootstrap
            bootstrap;

    @BeforeEach
    void setUp() {

        appUserRepository =
                mock(
                        AppUserRepository.class
                );

        passwordEncoder =
                mock(
                        PasswordEncoder.class
                );

        applicationArguments =
                mock(
                        ApplicationArguments.class
                );

        bootstrap =
                new PlatformAdminBootstrap(
                        appUserRepository,
                        passwordEncoder
                );
    }

    @Test
    void disabledBootstrapShouldNotAccessRepositoryOrCreateAccount() {

        configureBootstrap(
                false,
                "",
                "",
                ""
        );

        bootstrap.run(
                applicationArguments
        );

        verify(
                appUserRepository,
                never()
        ).existsByEmail(
                any()
        );

        verify(
                appUserRepository,
                never()
        ).save(
                any(AppUser.class)
        );

        verify(
                passwordEncoder,
                never()
        ).encode(
                any()
        );
    }

    @Test
    void validConfigurationShouldCreateActivePlatformAdmin() {

        configureBootstrap(
                true,
                " Platform Administrator ",
                " PLATFORM@EXAMPLE.COM ",
                "Strong@123"
        );

        when(
                appUserRepository.existsByEmail(
                        "platform@example.com"
                )
        ).thenReturn(false);

        when(
                passwordEncoder.encode(
                        "Strong@123"
                )
        ).thenReturn(
                "$2a$encoded-platform-password"
        );

        when(
                appUserRepository.save(
                        any(AppUser.class)
                )
        ).thenAnswer(invocation -> {

            AppUser user =
                    invocation.getArgument(0);

            user.setId(
                    1L
            );

            return user;
        });

        bootstrap.run(
                applicationArguments
        );

        ArgumentCaptor<AppUser> userCaptor =
                ArgumentCaptor.forClass(
                        AppUser.class
                );

        verify(
                appUserRepository
        ).save(
                userCaptor.capture()
        );

        AppUser savedUser =
                userCaptor.getValue();

        assertEquals(
                "Platform Administrator",
                savedUser.getName()
        );

        assertEquals(
                "platform@example.com",
                savedUser.getEmail()
        );

        assertEquals(
                "$2a$encoded-platform-password",
                savedUser.getPassword()
        );

        assertEquals(
                Role.PLATFORM_ADMIN,
                savedUser.getRole()
        );

        assertEquals(
                UserStatus.ACTIVE,
                savedUser.getStatus()
        );

        assertNull(
                savedUser.getShop()
        );

        assertEquals(
                0,
                savedUser.getTokenVersion()
        );

        assertEquals(
                0,
                savedUser.getFailedLoginAttempts()
        );

        assertNull(
                savedUser.getLockedUntil()
        );

        assertNull(
                savedUser.getPasswordChangedAt()
        );

        assertNull(
                savedUser.getLastLoginAt()
        );

        verify(
                appUserRepository
        ).existsByEmail(
                "platform@example.com"
        );

        verify(
                passwordEncoder
        ).encode(
                "Strong@123"
        );
    }

    @Test
    void existingEmailShouldSkipAccountCreation() {

        configureBootstrap(
                true,
                "Platform Administrator",
                " PLATFORM@EXAMPLE.COM ",
                "Strong@123"
        );

        when(
                appUserRepository.existsByEmail(
                        "platform@example.com"
                )
        ).thenReturn(true);

        bootstrap.run(
                applicationArguments
        );

        verify(
                appUserRepository
        ).existsByEmail(
                "platform@example.com"
        );

        verify(
                passwordEncoder,
                never()
        ).encode(
                any()
        );

        verify(
                appUserRepository,
                never()
        ).save(
                any(AppUser.class)
        );
    }

    @Test
    void blankNameShouldRejectBootstrapConfiguration() {

        configureBootstrap(
                true,
                "   ",
                "platform@example.com",
                "Strong@123"
        );

        IllegalStateException exception =
                assertThrows(
                        IllegalStateException.class,
                        () ->
                                bootstrap.run(
                                        applicationArguments
                                )
                );

        assertEquals(
                "PLATFORM_ADMIN bootstrap name is required",
                exception.getMessage()
        );

        verifyNoAccountCreation();
    }

    @Test
    void blankEmailShouldRejectBootstrapConfiguration() {

        configureBootstrap(
                true,
                "Platform Administrator",
                "   ",
                "Strong@123"
        );

        IllegalStateException exception =
                assertThrows(
                        IllegalStateException.class,
                        () ->
                                bootstrap.run(
                                        applicationArguments
                                )
                );

        assertEquals(
                "PLATFORM_ADMIN bootstrap email is required",
                exception.getMessage()
        );

        verifyNoAccountCreation();
    }

    @Test
    void blankPasswordShouldRejectBootstrapConfiguration() {

        configureBootstrap(
                true,
                "Platform Administrator",
                "platform@example.com",
                "   "
        );

        IllegalStateException exception =
                assertThrows(
                        IllegalStateException.class,
                        () ->
                                bootstrap.run(
                                        applicationArguments
                                )
                );

        assertEquals(
                "PLATFORM_ADMIN bootstrap password is required",
                exception.getMessage()
        );

        verifyNoAccountCreation();
    }

    @Test
    void shortPasswordShouldRejectBootstrapConfiguration() {

        configureBootstrap(
                true,
                "Platform Administrator",
                "platform@example.com",
                "Ab@123"
        );

        IllegalStateException exception =
                assertThrows(
                        IllegalStateException.class,
                        () ->
                                bootstrap.run(
                                        applicationArguments
                                )
                );

        assertEquals(
                "PLATFORM_ADMIN bootstrap password must contain at least 8 characters",
                exception.getMessage()
        );

        verifyNoAccountCreation();
    }

    private void configureBootstrap(
            boolean enabled,
            String name,
            String email,
            String password
    ) {
        ReflectionTestUtils.setField(
                bootstrap,
                "enabled",
                enabled
        );

        ReflectionTestUtils.setField(
                bootstrap,
                "platformAdminName",
                name
        );

        ReflectionTestUtils.setField(
                bootstrap,
                "platformAdminEmail",
                email
        );

        ReflectionTestUtils.setField(
                bootstrap,
                "platformAdminPassword",
                password
        );
    }

    private void verifyNoAccountCreation() {

        verify(
                appUserRepository,
                never()
        ).existsByEmail(
                any()
        );

        verify(
                passwordEncoder,
                never()
        ).encode(
                any()
        );

        verify(
                appUserRepository,
                never()
        ).save(
                any(AppUser.class)
        );
    }
}