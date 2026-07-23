package com.ibrahim.inventory.security.service;

import com.ibrahim.inventory.auth.refresh.RefreshTokenService;
import com.ibrahim.inventory.common.enums.ShopStatus;
import com.ibrahim.inventory.common.enums.UserStatus;
import com.ibrahim.inventory.entity.Shop;
import com.ibrahim.inventory.user.AppUser;
import com.ibrahim.inventory.user.AppUserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class SecurityRevocationService {

    private final AppUserRepository appUserRepository;
    private final RefreshTokenService refreshTokenService;

    public SecurityRevocationService(
            AppUserRepository appUserRepository,
            RefreshTokenService refreshTokenService
    ) {
        this.appUserRepository =
                appUserRepository;
        this.refreshTokenService =
                refreshTokenService;
    }

    /**
     * Used after a password change or password reset.
     */
    @Transactional
    public void revokeAfterPasswordChange(
            AppUser user
    ) {
        LocalDateTime currentTime =
                LocalDateTime.now();

        user.setPasswordChangedAt(currentTime);
        user.setFailedLoginAttempts(0);
        user.setLockedUntil(null);

        incrementTokenVersion(user);

        refreshTokenService
                .revokeAllSessions(user);

        appUserRepository.save(user);
    }

    /**
     * Used when one user is deactivated
     * or permanently locked.
     */
    @Transactional
    public void revokeUserAccess(
            AppUser user,
            UserStatus targetStatus
    ) {
        if (targetStatus != UserStatus.INACTIVE
                && targetStatus != UserStatus.LOCKED) {

            throw new IllegalArgumentException(
                    "Revocation status must be INACTIVE or LOCKED"
            );
        }

        user.setStatus(targetStatus);
        user.setFailedLoginAttempts(0);
        user.setLockedUntil(null);

        incrementTokenVersion(user);

        refreshTokenService
                .revokeAllSessions(user);

        appUserRepository.save(user);
    }

    /**
     * Revokes all authentication for one user
     * without changing user status.
     */
    @Transactional
    public void revokeAllAuthentication(
            AppUser user
    ) {
        incrementTokenVersion(user);

        refreshTokenService
                .revokeAllSessions(user);

        appUserRepository.save(user);
    }

    /**
     * Revokes authentication for every user
     * assigned to one Shop.
     *
     * Used when a Shop becomes:
     * - SUSPENDED
     * - CLOSED
     */
    @Transactional
    public void revokeShopAccess(
            Shop shop,
            ShopStatus targetStatus
    ) {
        if (targetStatus != ShopStatus.SUSPENDED
                && targetStatus != ShopStatus.CLOSED) {

            throw new IllegalArgumentException(
                    "Shop revocation status must be SUSPENDED or CLOSED"
            );
        }

        if (shop.getId() == null) {
            throw new IllegalArgumentException(
                    "Shop must already exist before revocation"
            );
        }

        List<AppUser> shopUsers =
                appUserRepository
                        .findAllByShop_Id(
                                shop.getId()
                        );

        for (AppUser user : shopUsers) {
            incrementTokenVersion(user);
            user.setFailedLoginAttempts(0);
            user.setLockedUntil(null);
        }

        if (!shopUsers.isEmpty()) {
            appUserRepository.saveAll(
                    shopUsers
            );
        }

        refreshTokenService
                .revokeAllSessionsByShop(
                        shop.getId()
                );

        shop.setStatus(targetStatus);
    }

    private void incrementTokenVersion(
            AppUser user
    ) {
        int currentVersion =
                user.getTokenVersion() == null
                        ? 0
                        : user.getTokenVersion();

        user.setTokenVersion(
                currentVersion + 1
        );
    }
}