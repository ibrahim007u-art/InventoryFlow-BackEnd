package com.ibrahim.inventory.demo.auth;

import com.ibrahim.inventory.common.enums.Role;
import com.ibrahim.inventory.common.enums.ShopStatus;
import com.ibrahim.inventory.common.enums.UserStatus;
import com.ibrahim.inventory.demo.DemoShopCode;
import com.ibrahim.inventory.entity.Shop;
import com.ibrahim.inventory.exception.InvalidRequestException;
import com.ibrahim.inventory.repository.ShopRepository;
import com.ibrahim.inventory.security.jwt.JwtService;
import com.ibrahim.inventory.security.service.AuthenticationPolicyService;
import com.ibrahim.inventory.user.AppUser;
import com.ibrahim.inventory.user.AppUserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;

@Service
public class DemoSessionService {

    private static final Logger LOGGER =
            LoggerFactory.getLogger(
                    DemoSessionService.class
            );

    private static final String TOKEN_TYPE =
            "Bearer";

    private static final String SESSION_TYPE =
            "DEMO";

    private final ShopRepository shopRepository;

    private final AppUserRepository
            appUserRepository;

    private final AuthenticationPolicyService
            authenticationPolicyService;

    private final JwtService jwtService;

    @Value("${app.demo.enabled:false}")
    private boolean demoEnabled;

    public DemoSessionService(
            ShopRepository shopRepository,
            AppUserRepository appUserRepository,
            AuthenticationPolicyService
                    authenticationPolicyService,
            JwtService jwtService
    ) {
        this.shopRepository =
                shopRepository;

        this.appUserRepository =
                appUserRepository;

        this.authenticationPolicyService =
                authenticationPolicyService;

        this.jwtService =
                jwtService;
    }

    /**
     * Creates an access-token-only public demo session.
     *
     * This method deliberately does not:
     * - verify or expose an account password;
     * - call RefreshTokenService;
     * - create a refresh_sessions row;
     * - update lastLoginAt;
     * - update failed-login counters;
     * - create an HttpOnly refresh cookie.
     */
    @Transactional(readOnly = true)
    public DemoSessionResponse createSession(
            DemoSessionRequest request
    ) {
        if (!demoEnabled) {
            throw new DemoSessionUnavailableException();
        }

        if (request == null) {
            throw new InvalidRequestException(
                    "Demo session request is required"
            );
        }

        DemoShopCode demoShopCode =
                parseShopCode(
                        request.shopCode()
                );

        Role requestedRole =
                parseRole(
                        request.role()
                );

        Shop demoShop =
                loadApprovedDemoShop(
                        demoShopCode,
                        requestedRole
                );

        AppUser demoUser =
                loadApprovedDemoUser(
                        demoShopCode,
                        demoShop,
                        requestedRole
                );

        validateAuthenticationPolicy(
                demoShopCode,
                requestedRole,
                demoUser
        );

        JwtService.IssuedDemoToken
                issuedToken =
                jwtService.generateDemoToken(
                        demoUser
                );

        return new DemoSessionResponse(
                issuedToken.token(),
                TOKEN_TYPE,
                SESSION_TYPE,
                issuedToken
                        .expiresInMilliseconds(),
                issuedToken.issuedAt(),
                issuedToken.expiresAt(),
                demoUser.getId(),
                demoUser.getName(),
                demoUser.getEmail(),
                demoUser.getRole().name(),
                demoShop.getId(),
                demoShop.getName(),
                demoShopCode.getCode(),
                true,
                true,
                false
        );
    }

    private DemoShopCode parseShopCode(
            String value
    ) {
        try {
            return DemoShopCode.fromValue(
                    value
            );

        } catch (IllegalArgumentException exception) {
            throw new InvalidRequestException(
                    "Unsupported demo Shop selection"
            );
        }
    }

    private Role parseRole(
            String value
    ) {
        if (value == null
                || value.isBlank()) {

            throw new InvalidRequestException(
                    "Demo role is required"
            );
        }

        Role role;

        try {
            role =
                    Role.valueOf(
                            value.trim()
                                    .toUpperCase(
                                            Locale.ROOT
                                    )
                    );

        } catch (IllegalArgumentException exception) {
            throw new InvalidRequestException(
                    "Unsupported demo role"
            );
        }

        if (role != Role.OWNER
                && role != Role.ADMIN
                && role != Role.STAFF) {

            throw new InvalidRequestException(
                    "Unsupported demo role"
            );
        }

        return role;
    }

    private Shop loadApprovedDemoShop(
            DemoShopCode demoShopCode,
            Role role
    ) {
        Shop shop =
                shopRepository
                        .findByDemoCodeAndDemoTrue(
                                demoShopCode
                                        .getCode()
                        )
                        .orElseThrow(() ->
                                unavailable(
                                        demoShopCode,
                                        role,
                                        "approved Shop was not found"
                                )
                        );

        validateDemoShop(
                shop,
                demoShopCode,
                role
        );

        return shop;
    }

    private AppUser loadApprovedDemoUser(
            DemoShopCode demoShopCode,
            Shop demoShop,
            Role role
    ) {
        List<AppUser> approvedAccounts =
                appUserRepository
                        .findApprovedDemoAccounts(
                                demoShop.getId(),
                                role
                        );

        if (approvedAccounts.size() != 1) {
            throw unavailable(
                    demoShopCode,
                    role,
                    "expected exactly one approved account"
            );
        }

        AppUser user =
                approvedAccounts.get(0);

        validateDemoUser(
                user,
                demoShop,
                demoShopCode,
                role
        );

        return user;
    }

    private void validateDemoShop(
            Shop shop,
            DemoShopCode expectedCode,
            Role role
    ) {
        if (shop.getId() == null) {
            throw unavailable(
                    expectedCode,
                    role,
                    "Shop ID is missing"
            );
        }

        if (!shop.isDemo()) {
            throw unavailable(
                    expectedCode,
                    role,
                    "Shop is not marked as demo"
            );
        }

        if (!expectedCode.getCode()
                .equals(
                        shop.getDemoCode()
                )) {

            throw unavailable(
                    expectedCode,
                    role,
                    "Shop code is inconsistent"
            );
        }

        if (!expectedCode.getShopName()
                .equals(
                        shop.getName()
                )) {

            throw unavailable(
                    expectedCode,
                    role,
                    "Shop name is inconsistent"
            );
        }

        if (shop.getStatus()
                != ShopStatus.ACTIVE) {

            throw unavailable(
                    expectedCode,
                    role,
                    "Shop is not ACTIVE"
            );
        }
    }

    private void validateDemoUser(
            AppUser user,
            Shop expectedShop,
            DemoShopCode expectedCode,
            Role expectedRole
    ) {
        if (user == null
                || user.getId() == null) {

            throw unavailable(
                    expectedCode,
                    expectedRole,
                    "user ID is missing"
            );
        }

        if (!user.isDemo()) {
            throw unavailable(
                    expectedCode,
                    expectedRole,
                    "user is not marked as demo"
            );
        }

        if (user.getRole()
                != expectedRole) {

            throw unavailable(
                    expectedCode,
                    expectedRole,
                    "user role is inconsistent"
            );
        }

        if (user.getStatus()
                != UserStatus.ACTIVE) {

            throw unavailable(
                    expectedCode,
                    expectedRole,
                    "user is not ACTIVE"
            );
        }

        if (user.getTokenVersion() == null
                || user.getTokenVersion() < 0) {

            throw unavailable(
                    expectedCode,
                    expectedRole,
                    "token version is invalid"
            );
        }

        Shop userShop =
                user.getShop();

        if (userShop == null
                || userShop.getId() == null
                || !expectedShop.getId()
                .equals(
                        userShop.getId()
                )) {

            throw unavailable(
                    expectedCode,
                    expectedRole,
                    "user Shop relationship is inconsistent"
            );
        }

        if (!userShop.isDemo()) {
            throw unavailable(
                    expectedCode,
                    expectedRole,
                    "user belongs to a non-demo Shop"
            );
        }

        if (!expectedCode.getCode()
                .equals(
                        userShop.getDemoCode()
                )) {

            throw unavailable(
                    expectedCode,
                    expectedRole,
                    "user Shop code is inconsistent"
            );
        }

        String expectedEmail =
                expectedCode
                        .getAccountEmail(
                                expectedRole
                        );

        if (user.getEmail() == null
                || !expectedEmail
                .equalsIgnoreCase(
                        user.getEmail()
                )) {

            throw unavailable(
                    expectedCode,
                    expectedRole,
                    "user identifier is inconsistent"
            );
        }

        if (user.getName() == null
                || user.getName().isBlank()) {

            throw unavailable(
                    expectedCode,
                    expectedRole,
                    "user display name is missing"
            );
        }

        LocalDateTime currentTime =
                LocalDateTime.now();

        if (authenticationPolicyService
                .isTemporarilyLocked(
                        user,
                        currentTime
                )) {

            throw unavailable(
                    expectedCode,
                    expectedRole,
                    "user is temporarily locked"
            );
        }
    }

    private void validateAuthenticationPolicy(
            DemoShopCode demoShopCode,
            Role role,
            AppUser user
    ) {
        try {
            authenticationPolicyService
                    .validateUserAndShop(
                            user
                    );

        } catch (RuntimeException exception) {
            throw unavailable(
                    demoShopCode,
                    role,
                    "authentication policy rejected the account"
            );
        }
    }

    private DemoSessionUnavailableException
    unavailable(
            DemoShopCode shopCode,
            Role role,
            String internalReason
    ) {
        LOGGER.warn(
                "Public demo session unavailable for Shop code {} and role {}. Reason: {}",
                shopCode == null
                        ? "UNKNOWN"
                        : shopCode.getCode(),
                role == null
                        ? "UNKNOWN"
                        : role.name(),
                internalReason
        );

        return new DemoSessionUnavailableException();
    }
}