package com.ibrahim.inventory.email;

/**
 * Represents one label-value detail displayed in an
 * InventoryFlow email summary section.
 */
public record EmailDetail(
        String label,
        String value
) {

    public EmailDetail {
        label = requireText(
                label,
                "Email detail label"
        );

        value = normalizeValue(value);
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

    private static String normalizeValue(
            String value
    ) {
        if (value == null
                || value.isBlank()) {

            return "Not available";
        }

        return value.trim();
    }
}