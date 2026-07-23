package com.ibrahim.inventory.team;

import com.ibrahim.inventory.common.enums.Role;

/**
 * Email contract for InventoryFlow Shop-team
 * invitations and member lifecycle notifications.
 *
 * Raw security tokens must never be stored or logged.
 */
public interface TeamInvitationEmailService {

    /**
     * Sends the first ADMIN or STAFF invitation.
     *
     * The raw token is used only to construct the email
     * invitation URL. It must never be stored or logged.
     */
    void sendTeamInvitation(
            String invitedEmail,
            String invitedName,
            Role invitedRole,
            String shopName,
            String invitedByName,
            String personalMessage,
            String rawToken,
            long expirationHours
    );

    /**
     * Sends a newly rotated invitation token after an
     * OWNER or ADMIN resends an eligible invitation.
     */
    void resendTeamInvitation(
            String invitedEmail,
            String invitedName,
            Role invitedRole,
            String shopName,
            String invitedByName,
            String personalMessage,
            String rawToken,
            long expirationHours
    );

    /**
     * Notifies the original manager after the invited
     * user accepts and creates a password.
     */
    void sendInvitationAcceptedNotification(
            String managerEmail,
            String managerName,
            String invitedName,
            String invitedEmail,
            Role invitedRole,
            String shopName
    );

    /**
     * Notifies the original OWNER or ADMIN after an
     * invited user declines a team invitation.
     */
    void sendInvitationDeclinedNotification(
            String managerEmail,
            String managerName,
            String invitedName,
            String invitedEmail,
            Role invitedRole,
            String shopName
    );

    /**
     * Notifies a user after manual account activation.
     */
    void sendAccountActivatedEmail(
            String userEmail,
            String userName,
            Role role,
            String shopName
    );

    /**
     * Notifies a user after account deactivation.
     */
    void sendAccountDeactivatedEmail(
            String userEmail,
            String userName,
            Role role,
            String shopName
    );

    /**
     * Notifies a user after account reactivation.
     */
    void sendAccountReactivatedEmail(
            String userEmail,
            String userName,
            Role role,
            String shopName
    );
}