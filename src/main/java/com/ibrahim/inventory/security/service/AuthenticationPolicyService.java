package com.ibrahim.inventory.security.service;

import com.ibrahim.inventory.common.enums.Role;
import com.ibrahim.inventory.common.enums.ShopStatus;
import com.ibrahim.inventory.common.enums.UserStatus;
import com.ibrahim.inventory.entity.Shop;
import com.ibrahim.inventory.exception.InvalidCredentialsException;
import com.ibrahim.inventory.user.AppUser;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

@Service
public class AuthenticationPolicyService {

    public void validateUserAndShop(AppUser user) {

        if (user.getStatus() != UserStatus.ACTIVE) {
            throw invalidCredentials();
        }

        if (user.getRole() == Role.PLATFORM_ADMIN) {
            return;
        }

        Shop shop = user.getShop();

        if (shop == null) {
            throw invalidCredentials();
        }

        ShopStatus shopStatus = shop.getStatus();

        if (shopStatus != ShopStatus.ACTIVE
                && shopStatus != ShopStatus.TRIAL) {

            throw invalidCredentials();
        }
    }

    public boolean isTemporarilyLocked(
            AppUser user,
            LocalDateTime currentTime
    ) {
        return user.getLockedUntil() != null
                && user.getLockedUntil().isAfter(currentTime);
    }

    public InvalidCredentialsException invalidCredentials() {
        return new InvalidCredentialsException(
                "Invalid email or password"
        );
    }
}