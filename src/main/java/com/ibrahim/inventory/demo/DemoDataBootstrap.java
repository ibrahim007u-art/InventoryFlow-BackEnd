package com.ibrahim.inventory.demo;

import com.ibrahim.inventory.common.enums.Role;
import com.ibrahim.inventory.common.enums.ShopStatus;
import com.ibrahim.inventory.common.enums.UserStatus;
import com.ibrahim.inventory.entity.Shop;
import com.ibrahim.inventory.repository.ShopRepository;
import com.ibrahim.inventory.user.AppUser;
import com.ibrahim.inventory.user.AppUserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.util.Base64;
import java.util.List;
import java.util.Optional;

@Component
@Order(20)
public class DemoDataBootstrap
        implements ApplicationRunner {

    private static final Logger LOGGER =
            LoggerFactory.getLogger(
                    DemoDataBootstrap.class
            );

    private static final List<Role> DEMO_ROLES =
            List.of(
                    Role.OWNER,
                    Role.ADMIN,
                    Role.STAFF
            );

    /*
     * Generates a high-entropy internal password.
     *
     * The plaintext value is never:
     * - logged
     * - returned through an API
     * - stored in frontend code
     * - written to configuration
     */
    private static final SecureRandom SECURE_RANDOM =
            new SecureRandom();

    private final ShopRepository shopRepository;
    private final AppUserRepository appUserRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${app.demo.enabled:false}")
    private boolean demoEnabled;

    @Value("${app.demo.bootstrap.enabled:false}")
    private boolean bootstrapEnabled;

    public DemoDataBootstrap(
            ShopRepository shopRepository,
            AppUserRepository appUserRepository,
            PasswordEncoder passwordEncoder
    ) {
        this.shopRepository =
                shopRepository;

        this.appUserRepository =
                appUserRepository;

        this.passwordEncoder =
                passwordEncoder;
    }

    @Override
    @Transactional
    public void run(
            ApplicationArguments arguments
    ) {
        if (!demoEnabled) {
            LOGGER.info(
                    "Public demo is disabled. Demo bootstrap skipped."
            );

            return;
        }

        if (!bootstrapEnabled) {
            LOGGER.info(
                    "Demo bootstrap is disabled. Existing demo data was not changed."
            );

            return;
        }

        int createdShopCount = 0;
        int createdUserCount = 0;

        for (DemoShopCode demoShopCode
                : DemoShopCode.values()) {

            BootstrapShopResult shopResult =
                    resolveOrCreateDemoShop(
                            demoShopCode
                    );

            Shop demoShop =
                    shopResult.shop();

            if (shopResult.created()) {
                createdShopCount++;
            }

            for (Role role : DEMO_ROLES) {
                boolean userCreated =
                        resolveOrCreateDemoUser(
                                demoShopCode,
                                demoShop,
                                role
                        );

                if (userCreated) {
                    createdUserCount++;
                }
            }
        }

        LOGGER.info(
                "Demo bootstrap completed safely. "
                        + "Created Shops: {}, "
                        + "created users: {}.",
                createdShopCount,
                createdUserCount
        );
    }

    private BootstrapShopResult
    resolveOrCreateDemoShop(
            DemoShopCode demoShopCode
    ) {
        Optional<Shop> existingDemoShop =
                shopRepository
                        .findByDemoCodeAndDemoTrue(
                                demoShopCode.getCode()
                        );

        if (existingDemoShop.isPresent()) {
            Shop shop =
                    existingDemoShop.get();

            validateExistingDemoShop(
                    shop,
                    demoShopCode
            );

            return new BootstrapShopResult(
                    shop,
                    false
            );
        }

        /*
         * Defensive consistency check.
         *
         * A demo code must never belong to a Shop that
         * is not returned as an approved demo Shop.
         */
        if (shopRepository.existsByDemoCode(
                demoShopCode.getCode()
        )) {
            throw new IllegalStateException(
                    "Demo Shop code is already assigned "
                            + "to an invalid Shop configuration: "
                            + demoShopCode.getCode()
            );
        }

        Shop demoShop =
                new Shop();

        demoShop.setName(
                demoShopCode.getShopName()
        );

        demoShop.setStatus(
                ShopStatus.ACTIVE
        );

        demoShop.setDemo(true);

        demoShop.setDemoCode(
                demoShopCode.getCode()
        );

        Shop savedShop =
                shopRepository.save(
                        demoShop
                );

        LOGGER.info(
                "Created approved demo Shop: {}.",
                demoShopCode.getCode()
        );

        return new BootstrapShopResult(
                savedShop,
                true
        );
    }

    private boolean resolveOrCreateDemoUser(
            DemoShopCode demoShopCode,
            Shop demoShop,
            Role role
    ) {
        String accountEmail =
                demoShopCode
                        .getAccountEmail(role)
                        .trim()
                        .toLowerCase();

        Optional<AppUser> existingUser =
                appUserRepository
                        .findWithShopByEmail(
                                accountEmail
                        );

        if (existingUser.isPresent()) {
            validateExistingDemoUser(
                    existingUser.get(),
                    demoShop,
                    role,
                    accountEmail
            );

            return false;
        }

        /*
         * Do not silently create another demo account
         * when the Shop-role combination already has a
         * differently configured demo account.
         */
        boolean roleAccountAlreadyExists =
                appUserRepository
                        .existsByShop_IdAndRoleAndDemoTrue(
                                demoShop.getId(),
                                role
                        );

        if (roleAccountAlreadyExists) {
            throw new IllegalStateException(
                    "A demo account already exists for "
                            + demoShopCode.getCode()
                            + " and role "
                            + role
                            + ", but its deterministic "
                            + "email identifier does not match."
            );
        }

        AppUser demoUser =
                new AppUser();

        demoUser.setName(
                demoShopCode.getAccountName(
                        role
                )
        );

        demoUser.setEmail(
                accountEmail
        );

        demoUser.setPassword(
                passwordEncoder.encode(
                        generateInternalPassword()
                )
        );

        demoUser.setRole(role);

        demoUser.setStatus(
                UserStatus.ACTIVE
        );

        demoUser.setShop(
                demoShop
        );

        demoUser.setDemo(true);

        demoUser.setTokenVersion(0);
        demoUser.setFailedLoginAttempts(0);
        demoUser.setLockedUntil(null);
        demoUser.setPasswordChangedAt(null);
        demoUser.setLastLoginAt(null);

        appUserRepository.save(
                demoUser
        );

        LOGGER.info(
                "Created approved demo account for Shop {} and role {}.",
                demoShopCode.getCode(),
                role
        );

        return true;
    }

    private void validateExistingDemoShop(
            Shop shop,
            DemoShopCode expectedCode
    ) {
        if (shop.getId() == null) {
            throw new IllegalStateException(
                    "Existing demo Shop does not have an ID"
            );
        }

        if (!shop.isDemo()) {
            throw new IllegalStateException(
                    "Configured demo Shop is not marked as demo: "
                            + expectedCode.getCode()
            );
        }

        if (shop.getDemoCode() == null
                || !shop.getDemoCode()
                .equals(
                        expectedCode.getCode()
                )) {

            throw new IllegalStateException(
                    "Demo Shop code does not match the "
                            + "deterministic bootstrap configuration: "
                            + expectedCode.getCode()
            );
        }

        if (!expectedCode
                .getShopName()
                .equals(shop.getName())) {

            throw new IllegalStateException(
                    "Demo Shop name does not match the "
                            + "deterministic bootstrap configuration: "
                            + expectedCode.getCode()
            );
        }

        if (shop.getStatus()
                != ShopStatus.ACTIVE) {

            throw new IllegalStateException(
                    "Demo Shop must remain ACTIVE: "
                            + expectedCode.getCode()
            );
        }
    }

    private void validateExistingDemoUser(
            AppUser user,
            Shop expectedShop,
            Role expectedRole,
            String expectedEmail
    ) {
        if (user.getId() == null) {
            throw new IllegalStateException(
                    "Existing demo account does not have an ID"
            );
        }

        if (!user.isDemo()) {
            throw new IllegalStateException(
                    "Deterministic demo email belongs "
                            + "to a normal user account"
            );
        }

        if (user.getRole()
                != expectedRole) {

            throw new IllegalStateException(
                    "Existing demo account has the "
                            + "wrong role for "
                            + expectedEmail
            );
        }

        if (user.getStatus()
                != UserStatus.ACTIVE) {

            throw new IllegalStateException(
                    "Demo account must remain ACTIVE for "
                            + expectedEmail
            );
        }

        if (user.getShop() == null
                || user.getShop().getId() == null
                || expectedShop.getId() == null
                || !user.getShop()
                .getId()
                .equals(
                        expectedShop.getId()
                )) {

            throw new IllegalStateException(
                    "Existing demo account belongs "
                            + "to the wrong Shop"
            );
        }

        if (!user.getShop().isDemo()) {
            throw new IllegalStateException(
                    "Existing demo account belongs "
                            + "to a non-demo Shop"
            );
        }

        if (!user.getEmail()
                .equalsIgnoreCase(
                        expectedEmail
                )) {

            throw new IllegalStateException(
                    "Existing demo account email does "
                            + "not match the deterministic identifier"
            );
        }
    }

    private String generateInternalPassword() {
        byte[] randomBytes =
                new byte[32];

        SECURE_RANDOM.nextBytes(
                randomBytes
        );

        /*
         * Produces a 43-character URL-safe value.
         *
         * It remains below BCrypt's practical
         * 72-byte password-input limit.
         */
        return Base64
                .getUrlEncoder()
                .withoutPadding()
                .encodeToString(
                        randomBytes
                );
    }

    private record BootstrapShopResult(
            Shop shop,
            boolean created
    ) {
    }
}