package com.ibrahim.inventory.security.demo;

import com.ibrahim.inventory.entity.Shop;
import com.ibrahim.inventory.user.AppUser;

/**
 * Central fail-closed policy for identifying permanent
 * public-demo accounts.
 *
 * A user is treated as a demo account when either:
 * - the AppUser is marked as demo; or
 * - the assigned Shop is marked as demo.
 *
 * The OR condition is intentional. An inconsistent flag
 * must never allow a demo account into normal credential,
 * refresh-token, or password-reset workflows.
 */
public final class DemoAccountPolicy {

    private DemoAccountPolicy() {
    }

    public static boolean isDemoAccount(
            AppUser user
    ) {
        if (user == null) {
            return false;
        }

        if (user.isDemo()) {
            return true;
        }

        Shop shop =
                user.getShop();

        return shop != null
                && shop.isDemo();
    }
}