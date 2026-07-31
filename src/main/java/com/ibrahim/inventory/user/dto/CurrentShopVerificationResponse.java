package com.ibrahim.inventory.user.dto;

import com.ibrahim.inventory.common.enums.Role;
import com.ibrahim.inventory.common.enums.ShopStatus;
import com.ibrahim.inventory.common.enums.UserStatus;

/**
 * Verification response for the authoritative authenticated
 * user and Shop context.
 *
 * The Shop information in this response is derived from:
 *
 * authenticated JWT principal
 *     -> persisted AppUser
 *     -> AppUser.shop
 *
 * No request-provided Shop ID is accepted.
 */
public record CurrentShopVerificationResponse(

        Long userId,

        String userName,

        String userEmail,

        Role role,

        UserStatus userStatus,

        boolean demoUser,

        Long shopId,

        String shopName,

        ShopStatus shopStatus,

        boolean demoShop,

        String demoCode
) {
}