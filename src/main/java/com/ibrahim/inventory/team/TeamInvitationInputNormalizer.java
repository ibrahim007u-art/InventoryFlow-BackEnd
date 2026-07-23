package com.ibrahim.inventory.team;

import com.ibrahim.inventory.common.enums.Role;
import com.ibrahim.inventory.exception.TeamInvitationException;
import com.ibrahim.inventory.team.dto.CreateTeamInvitationRequest;
import org.springframework.stereotype.Component;

import java.util.Locale;

@Component
public class TeamInvitationInputNormalizer {

    private static final int MAX_NAME_LENGTH = 100;
    private static final int MAX_EMAIL_LENGTH = 150;
    private static final int MAX_MESSAGE_LENGTH = 500;

    /**
     * Normalizes and validates an OWNER invitation request.
     *
     * Bean Validation runs at the controller boundary later,
     * but this component still protects service-level calls
     * and provides one canonical representation.
     */
    public NormalizedTeamInvitationInput normalizeOwnerRequest(
            CreateTeamInvitationRequest request
    ) {
        if (request == null) {
            throw TeamInvitationException.badRequest(
                    "Team invitation request is required"
            );
        }

        String normalizedName =
                normalizeRequiredText(
                        request.getName(),
                        "Invited user name is required",
                        MAX_NAME_LENGTH,
                        "Invited user name must not exceed 100 characters"
                );

        String normalizedEmail =
                normalizeEmail(
                        request.getEmail()
                );

        Role normalizedRole =
                normalizeOwnerRole(
                        request.getRole()
                );

        String normalizedMessage =
                normalizeOptionalMessage(
                        request.getMessage()
                );

        return new NormalizedTeamInvitationInput(
                normalizedName,
                normalizedEmail,
                normalizedRole,
                normalizedMessage
        );
    }

    /**
     * ADMIN invitations never accept a role from the
     * frontend. The backend always assigns STAFF.
     */
    public NormalizedTeamInvitationInput normalizeAdminRequest(
            String name,
            String email,
            String message
    ) {
        String normalizedName =
                normalizeRequiredText(
                        name,
                        "Invited user name is required",
                        MAX_NAME_LENGTH,
                        "Invited user name must not exceed 100 characters"
                );

        String normalizedEmail =
                normalizeEmail(email);

        String normalizedMessage =
                normalizeOptionalMessage(message);

        return new NormalizedTeamInvitationInput(
                normalizedName,
                normalizedEmail,
                Role.STAFF,
                normalizedMessage
        );
    }

    public String normalizeEmail(
            String email
    ) {
        String normalizedEmail =
                normalizeRequiredText(
                        email,
                        "Invited user email is required",
                        MAX_EMAIL_LENGTH,
                        "Invited user email must not exceed 150 characters"
                )
                        .toLowerCase(Locale.ROOT);

        if (!isReasonableEmail(normalizedEmail)) {
            throw TeamInvitationException.badRequest(
                    "Invited user email format is invalid"
            );
        }

        return normalizedEmail;
    }

    public Role normalizeOwnerRole(
            String role
    ) {
        if (role == null || role.isBlank()) {
            throw TeamInvitationException.badRequest(
                    "Invited role is required"
            );
        }

        Role normalizedRole;

        try {
            normalizedRole =
                    Role.valueOf(
                            role.trim()
                                    .toUpperCase(Locale.ROOT)
                    );
        } catch (IllegalArgumentException exception) {
            throw TeamInvitationException.badRequest(
                    "Invited role must be ADMIN or STAFF"
            );
        }

        if (normalizedRole != Role.ADMIN
                && normalizedRole != Role.STAFF) {

            throw TeamInvitationException.badRequest(
                    "Invited role must be ADMIN or STAFF"
            );
        }

        return normalizedRole;
    }

    public String normalizeOptionalMessage(
            String message
    ) {
        if (message == null || message.isBlank()) {
            return null;
        }

        String normalizedMessage =
                message.trim();

        if (normalizedMessage.length()
                > MAX_MESSAGE_LENGTH) {

            throw TeamInvitationException.badRequest(
                    "Invitation message must not exceed 500 characters"
            );
        }

        return normalizedMessage;
    }

    private String normalizeRequiredText(
            String value,
            String requiredMessage,
            int maximumLength,
            String maximumLengthMessage
    ) {
        if (value == null || value.isBlank()) {
            throw TeamInvitationException.badRequest(
                    requiredMessage
            );
        }

        String normalizedValue =
                value.trim();

        if (normalizedValue.length()
                > maximumLength) {

            throw TeamInvitationException.badRequest(
                    maximumLengthMessage
            );
        }

        return normalizedValue;
    }

    private boolean isReasonableEmail(
            String email
    ) {
        int atIndex =
                email.indexOf('@');

        int lastDotIndex =
                email.lastIndexOf('.');

        return atIndex > 0
                && atIndex
                == email.lastIndexOf('@')
                && lastDotIndex > atIndex + 1
                && lastDotIndex
                < email.length() - 1
                && email.chars()
                .noneMatch(Character::isWhitespace);
    }

    public record NormalizedTeamInvitationInput(
            String invitedName,
            String invitedEmail,
            Role invitedRole,
            String message
    ) {
    }
}