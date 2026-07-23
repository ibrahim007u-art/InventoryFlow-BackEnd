package com.ibrahim.inventory.email;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.util.UriComponentsBuilder;

/**
 * Builds frontend URLs used by InventoryFlow emails.
 *
 * Raw security tokens are used only while constructing
 * links. They must never be stored or logged here.
 */
@Component
public class EmailLinkBuilder {

    private final String resetPasswordUrl;
    private final String platformOnboardingUrl;
    private final String ownerInvitationUrl;
    private final String teamInvitationUrl;
    private final String loginUrl;

    public EmailLinkBuilder(
            @Value(
                    "${app.frontend.reset-password-url}"
            )
            String resetPasswordUrl,

            @Value(
                    "${app.frontend.platform-onboarding-url}"
            )
            String platformOnboardingUrl,

            @Value(
                    "${app.frontend.owner-invitation-url}"
            )
            String ownerInvitationUrl,

            @Value(
                    "${app.frontend.team-invitation-url}"
            )
            String teamInvitationUrl,

            @Value(
                    "${app.frontend.login-url}"
            )
            String loginUrl
    ) {
        this.resetPasswordUrl =
                normalizeBaseUrl(
                        resetPasswordUrl,
                        "Password reset URL"
                );

        this.platformOnboardingUrl =
                normalizeBaseUrl(
                        platformOnboardingUrl,
                        "Platform onboarding URL"
                );

        this.ownerInvitationUrl =
                normalizeBaseUrl(
                        ownerInvitationUrl,
                        "OWNER invitation URL"
                );

        this.teamInvitationUrl =
                normalizeBaseUrl(
                        teamInvitationUrl,
                        "Team invitation URL"
                );

        this.loginUrl =
                normalizeBaseUrl(
                        loginUrl,
                        "Login URL"
                );
    }

    public String buildPasswordResetLink(
            String rawToken
    ) {
        return buildTokenLink(
                resetPasswordUrl,
                rawToken
        );
    }

    public String buildOwnerInvitationLink(
            String rawToken
    ) {
        return buildTokenLink(
                ownerInvitationUrl,
                rawToken
        );
    }

    public String buildTeamInvitationLink(
            String rawToken
    ) {
        return buildTokenLink(
                teamInvitationUrl,
                rawToken
        );
    }

    public String getPlatformOnboardingLink() {
        return platformOnboardingUrl;
    }

    public String getLoginLink() {
        return loginUrl;
    }

    private String buildTokenLink(
            String baseUrl,
            String rawToken
    ) {
        String normalizedToken =
                requireToken(rawToken);

        return UriComponentsBuilder
                .fromUriString(baseUrl)
                .replaceQueryParam(
                        "token",
                        normalizedToken
                )
                .build()
                .encode()
                .toUriString();
    }

    private String normalizeBaseUrl(
            String value,
            String propertyName
    ) {
        if (value == null
                || value.isBlank()) {

            throw new IllegalArgumentException(
                    propertyName + " is required"
            );
        }

        String normalized =
                value.trim();

        try {
            UriComponentsBuilder
                    .fromUriString(normalized)
                    .build();

            return normalized;

        } catch (IllegalArgumentException exception) {
            throw new IllegalArgumentException(
                    propertyName + " is invalid",
                    exception
            );
        }
    }

    private String requireToken(
            String rawToken
    ) {
        if (rawToken == null
                || rawToken.isBlank()) {

            throw new IllegalArgumentException(
                    "Raw email security token is required"
            );
        }

        return rawToken.trim();
    }
}