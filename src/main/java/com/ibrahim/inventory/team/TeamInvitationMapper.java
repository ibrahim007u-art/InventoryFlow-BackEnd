package com.ibrahim.inventory.team;

import com.ibrahim.inventory.team.dto.TeamInvitationActionResponse;
import com.ibrahim.inventory.team.dto.TeamInvitationResponse;
import com.ibrahim.inventory.user.AppUser;
import org.springframework.stereotype.Component;

@Component
public class TeamInvitationMapper {

    /**
     * Converts a TeamInvitation entity into the complete
     * manager-facing invitation response.
     */
    public TeamInvitationResponse toResponse(
            TeamInvitation invitation
    ) {
        if (invitation == null) {
            return null;
        }

        AppUser invitedByUser =
                invitation.getInvitedByUser();

        AppUser createdUser =
                invitation.getCreatedUser();

        return new TeamInvitationResponse(
                invitation.getId(),

                invitation.getShop() == null
                        ? null
                        : invitation.getShop().getId(),

                invitation.getShop() == null
                        ? null
                        : invitation.getShop().getName(),

                invitation.getInvitedName(),

                invitation.getInvitedEmail(),

                invitation.getInvitedRole(),

                invitation.getStatus(),

                invitation.getMessage(),

                invitation.getExpiresAt(),

                invitation.getAcceptedAt(),

                invitation.getDeclinedAt(),

                invitation.getCancelledAt(),

                invitedByUser == null
                        ? null
                        : invitedByUser.getId(),

                invitedByUser == null
                        ? null
                        : invitedByUser.getName(),

                invitedByUser == null
                        ? null
                        : invitedByUser.getEmail(),

                invitedByUser == null
                        ? null
                        : invitedByUser.getRole(),

                createdUser == null
                        ? null
                        : createdUser.getId(),

                createdUser == null
                        ? null
                        : createdUser.getName(),

                createdUser == null
                        ? null
                        : createdUser.getEmail(),

                createdUser == null
                        ? null
                        : createdUser.getRole(),

                createdUser == null
                        ? null
                        : createdUser.getStatus(),

                invitation.getCreatedAt(),

                invitation.getUpdatedAt()
        );
    }

    /**
     * Creates the compact response returned after:
     *
     * - invitation creation
     * - invitation resend
     * - invitation cancellation
     */
    public TeamInvitationActionResponse toActionResponse(
            TeamInvitation invitation,
            String responseMessage
    ) {
        if (invitation == null) {
            return null;
        }

        return new TeamInvitationActionResponse(
                invitation.getId(),

                invitation.getShop() == null
                        ? null
                        : invitation.getShop().getId(),

                invitation.getShop() == null
                        ? null
                        : invitation.getShop().getName(),

                invitation.getInvitedName(),

                invitation.getInvitedEmail(),

                invitation.getInvitedRole(),

                invitation.getStatus(),

                invitation.getExpiresAt(),

                invitation.getCancelledAt(),

                responseMessage
        );
    }
}