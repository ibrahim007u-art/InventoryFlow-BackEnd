package com.ibrahim.inventory.demo;

import com.ibrahim.inventory.common.enums.Role;

import java.util.Arrays;
import java.util.Locale;

public enum DemoShopCode {

    NOVA_RETAIL(
            "Nova Retail Mart",
            "nova"
    ),

    METRO_MOBILE(
            "Metro Mobile Store",
            "metro"
    ),

    GREENCARE_WELLNESS(
            "GreenCare Wellness Store",
            "greencare"
    );

    private static final String DEMO_EMAIL_DOMAIN =
            "demo.inventoryflow.invalid";

    private final String shopName;
    private final String accountPrefix;

    DemoShopCode(
            String shopName,
            String accountPrefix
    ) {
        this.shopName = shopName;
        this.accountPrefix = accountPrefix;
    }

    public String getShopName() {
        return shopName;
    }

    public String getCode() {
        return name();
    }

    /**
     * Returns the deterministic internal email identifier
     * for one approved demo role.
     *
     * These addresses use the reserved .invalid domain and
     * must never be used for email delivery.
     */
    public String getAccountEmail(
            Role role
    ) {
        validateDemoRole(role);

        return accountPrefix
                + "."
                + role.name()
                .toLowerCase(Locale.ROOT)
                + "@"
                + DEMO_EMAIL_DOMAIN;
    }

    /**
     * Returns the professional display name used for a
     * permanent demo account.
     */
    public String getAccountName(
            Role role
    ) {
        validateDemoRole(role);

        String roleLabel =
                switch (role) {
                    case OWNER -> "Owner";
                    case ADMIN -> "Admin";
                    case STAFF -> "Staff";
                    case PLATFORM_ADMIN ->
                            throw unsupportedRole(role);
                };

        return shopName
                + " Demo "
                + roleLabel;
    }

    /**
     * Converts a public request value into an approved
     * demo-Shop code.
     *
     * This method does not accept unknown or blank values.
     */
    public static DemoShopCode fromValue(
            String value
    ) {
        if (value == null
                || value.isBlank()) {

            throw new IllegalArgumentException(
                    "Demo Shop code is required"
            );
        }

        String normalizedValue =
                value.trim()
                        .toUpperCase(
                                Locale.ROOT
                        );

        return Arrays.stream(values())
                .filter(demoShopCode ->
                        demoShopCode.name()
                                .equals(
                                        normalizedValue
                                )
                )
                .findFirst()
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Unsupported demo Shop code"
                        )
                );
    }

    /**
     * Only OWNER, ADMIN and STAFF may be used by the
     * public demo.
     */
    private void validateDemoRole(
            Role role
    ) {
        if (role == null) {
            throw new IllegalArgumentException(
                    "Demo role is required"
            );
        }

        if (role == Role.PLATFORM_ADMIN) {
            throw unsupportedRole(role);
        }
    }

    private IllegalArgumentException
    unsupportedRole(
            Role role
    ) {
        return new IllegalArgumentException(
                role
                        + " is not supported by the public demo"
        );
    }
}