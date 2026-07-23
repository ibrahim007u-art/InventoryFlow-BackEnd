package com.ibrahim.inventory.bootstrap;

import com.ibrahim.inventory.common.enums.Role;
import com.ibrahim.inventory.common.enums.UserStatus;
import com.ibrahim.inventory.user.AppUser;
import com.ibrahim.inventory.user.AppUserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class PlatformAdminBootstrap
        implements ApplicationRunner {

    private final AppUserRepository appUserRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${app.bootstrap.platform-admin.enabled:false}")
    private boolean enabled;

    @Value("${app.bootstrap.platform-admin.name:}")
    private String platformAdminName;

    @Value("${app.bootstrap.platform-admin.email:}")
    private String platformAdminEmail;

    @Value("${app.bootstrap.platform-admin.password:}")
    private String platformAdminPassword;

    public PlatformAdminBootstrap(
            AppUserRepository appUserRepository,
            PasswordEncoder passwordEncoder
    ) {
        this.appUserRepository = appUserRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(
            ApplicationArguments arguments
    ) {
        if (!enabled) {
            return;
        }

        validateConfiguration();

        String normalizedEmail =
                platformAdminEmail
                        .trim()
                        .toLowerCase();

        if (appUserRepository.existsByEmail(
                normalizedEmail
        )) {
            System.out.println(
                    "PLATFORM_ADMIN bootstrap skipped: account already exists."
            );

            return;
        }

        AppUser platformAdmin =
                new AppUser();

        platformAdmin.setName(
                platformAdminName.trim()
        );

        platformAdmin.setEmail(
                normalizedEmail
        );

        platformAdmin.setPassword(
                passwordEncoder.encode(
                        platformAdminPassword
                )
        );

        platformAdmin.setRole(
                Role.PLATFORM_ADMIN
        );

        platformAdmin.setStatus(
                UserStatus.ACTIVE
        );

        /*
         * PLATFORM_ADMIN belongs to the InventoryFlow platform,
         * not to one customer Shop.
         */
        platformAdmin.setShop(null);

        platformAdmin.setTokenVersion(0);
        platformAdmin.setFailedLoginAttempts(0);
        platformAdmin.setLockedUntil(null);
        platformAdmin.setPasswordChangedAt(null);
        platformAdmin.setLastLoginAt(null);

        appUserRepository.save(
                platformAdmin
        );

        System.out.println(
                "Initial PLATFORM_ADMIN account created successfully."
        );
    }

    private void validateConfiguration() {

        if (platformAdminName == null
                || platformAdminName.isBlank()) {

            throw new IllegalStateException(
                    "PLATFORM_ADMIN bootstrap name is required"
            );
        }

        if (platformAdminEmail == null
                || platformAdminEmail.isBlank()) {

            throw new IllegalStateException(
                    "PLATFORM_ADMIN bootstrap email is required"
            );
        }

        if (platformAdminPassword == null
                || platformAdminPassword.isBlank()) {

            throw new IllegalStateException(
                    "PLATFORM_ADMIN bootstrap password is required"
            );
        }

        if (platformAdminPassword.length() < 8) {

            throw new IllegalStateException(
                    "PLATFORM_ADMIN bootstrap password must contain at least 8 characters"
            );
        }
    }
}