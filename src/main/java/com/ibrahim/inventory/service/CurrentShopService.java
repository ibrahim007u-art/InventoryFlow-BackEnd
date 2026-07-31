package com.ibrahim.inventory.service;

import com.ibrahim.inventory.common.enums.Role;
import com.ibrahim.inventory.entity.Shop;
import com.ibrahim.inventory.exception.InvalidCredentialsException;
import com.ibrahim.inventory.exception.TenantAccessException;
import com.ibrahim.inventory.security.service.AuthenticationPolicyService;
import com.ibrahim.inventory.user.AppUser;
import com.ibrahim.inventory.user.AppUserRepository;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;

@Service
@Transactional(readOnly = true)
public class CurrentShopService {

    private final AppUserRepository
            appUserRepository;

    private final AuthenticationPolicyService
            authenticationPolicyService;

    public CurrentShopService(
            AppUserRepository appUserRepository,
            AuthenticationPolicyService authenticationPolicyService
    ) {
        this.appUserRepository =
                appUserRepository;

        this.authenticationPolicyService =
                authenticationPolicyService;
    }

    /**
     * Returns the authoritative authenticated user and
     * Shop context for tenant-owned business operations.
     *
     * The Shop is resolved only from the authenticated
     * user's persisted database relationship.
     *
     * No controller, request body, query parameter or
     * frontend value may choose the current Shop.
     */
    public CurrentShopContext requireCurrentContext() {

        Authentication authentication =
                SecurityContextHolder
                        .getContext()
                        .getAuthentication();

        validateAuthentication(
                authentication
        );

        String normalizedEmail =
                authentication
                        .getName()
                        .trim()
                        .toLowerCase(
                                Locale.ROOT
                        );

        AppUser authenticatedUser =
                appUserRepository
                        .findWithShopByEmail(
                                normalizedEmail
                        )
                        .orElseThrow(() ->
                                TenantAccessException
                                        .unauthorized(
                                                "Authenticated user could not be resolved"
                                        )
                        );

        validateAuthenticatedUser(
                authenticatedUser
        );

        Shop currentShop =
                authenticatedUser.getShop();

        validateCurrentShop(
                currentShop
        );

        return new CurrentShopContext(
                authenticatedUser,
                currentShop
        );
    }

    /**
     * Returns the authoritative authenticated database
     * user for a Shop-owned operation.
     */
    public AppUser requireCurrentUser() {
        return requireCurrentContext()
                .user();
    }

    /**
     * Returns the authoritative Shop assigned to the
     * authenticated database user.
     */
    public Shop requireCurrentShop() {
        return requireCurrentContext()
                .shop();
    }

    /**
     * Returns the authoritative Shop ID used by scoped
     * repository queries.
     */
    public Long requireCurrentShopId() {
        return requireCurrentContext()
                .shop()
                .getId();
    }

    private void validateAuthentication(
            Authentication authentication
    ) {
        if (authentication == null
                || !authentication.isAuthenticated()
                || authentication
                instanceof AnonymousAuthenticationToken
                || authentication.getName() == null
                || authentication.getName().isBlank()) {

            throw TenantAccessException
                    .unauthorized(
                            "Authentication is required"
                    );
        }
    }

    private void validateAuthenticatedUser(
            AppUser authenticatedUser
    ) {
        try {
            authenticationPolicyService
                    .validateUserAndShop(
                            authenticatedUser
                    );

        } catch (
                InvalidCredentialsException exception
        ) {
            throw TenantAccessException
                    .unauthorized(
                            "Authenticated account is not permitted to access Shop resources"
                    );
        }

        Role role =
                authenticatedUser.getRole();

        if (role == Role.PLATFORM_ADMIN) {
            throw TenantAccessException
                    .forbidden(
                            "PLATFORM_ADMIN cannot access Shop-owned resources"
                    );
        }

        if (role != Role.OWNER
                && role != Role.ADMIN
                && role != Role.STAFF) {

            throw TenantAccessException
                    .forbidden(
                            "Authenticated role cannot access Shop-owned resources"
                    );
        }
    }

    private void validateCurrentShop(
            Shop currentShop
    ) {
        if (currentShop == null
                || currentShop.getId() == null) {

            throw TenantAccessException
                    .forbidden(
                            "Authenticated user is not assigned to a valid Shop"
                    );
        }
    }

    /**
     * Immutable tenant context returned to Shop-owned
     * services.
     */
    public record CurrentShopContext(
            AppUser user,
            Shop shop
    ) {
        public CurrentShopContext {
            if (user == null) {
                throw new IllegalArgumentException(
                        "Current user is required"
                );
            }

            if (shop == null
                    || shop.getId() == null) {

                throw new IllegalArgumentException(
                        "Current Shop is required"
                );
            }
        }
    }
}