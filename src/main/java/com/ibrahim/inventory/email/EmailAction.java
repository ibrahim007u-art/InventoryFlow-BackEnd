package com.ibrahim.inventory.email;

/**
 * Represents the primary call-to-action displayed
 * inside an InventoryFlow email.
 */
public record EmailAction(
        String label,
        String url
) {

    public EmailAction {
        label = requireText(
                label,
                "Email action label"
        );

        url = requireText(
                url,
                "Email action URL"
        );
    }

    private static String requireText(
            String value,
            String fieldName
    ) {
        if (value == null
                || value.isBlank()) {

            throw new IllegalArgumentException(
                    fieldName + " is required"
            );
        }

        return value.trim();
    }
}