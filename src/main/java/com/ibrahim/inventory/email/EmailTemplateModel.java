package com.ibrahim.inventory.email;

import java.util.List;

/**
 * Immutable content model used by the shared
 * InventoryFlow email renderer.
 *
 * All values remain plain text. HTML escaping is applied
 * later by EmailTemplateRenderer.
 */
public record EmailTemplateModel(

        String previewText,

        String purposeLabel,

        String heading,

        String recipientName,

        List<String> paragraphs,

        List<EmailDetail> details,

        EmailAction primaryAction,

        String notice,

        String footerText
) {

    public EmailTemplateModel {
        previewText = normalizeOptionalText(
                previewText
        );

        purposeLabel = requireText(
                purposeLabel,
                "Email purpose label"
        );

        heading = requireText(
                heading,
                "Email heading"
        );

        recipientName = normalizeRecipientName(
                recipientName
        );

        paragraphs = normalizeParagraphs(
                paragraphs
        );

        details = details == null
                ? List.of()
                : List.copyOf(details);

        notice = normalizeOptionalText(
                notice
        );

        footerText = normalizeFooterText(
                footerText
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

    private static String normalizeOptionalText(
            String value
    ) {
        if (value == null
                || value.isBlank()) {

            return "";
        }

        return value.trim();
    }

    private static String normalizeRecipientName(
            String recipientName
    ) {
        if (recipientName == null
                || recipientName.isBlank()) {

            return "there";
        }

        return recipientName.trim();
    }

    private static List<String> normalizeParagraphs(
            List<String> paragraphs
    ) {
        if (paragraphs == null) {
            return List.of();
        }

        return paragraphs.stream()
                .filter(value ->
                        value != null
                                && !value.isBlank()
                )
                .map(String::trim)
                .toList();
    }

    private static String normalizeFooterText(
            String footerText
    ) {
        if (footerText == null
                || footerText.isBlank()) {

            return "InventoryFlow";
        }

        return footerText.trim();
    }
}