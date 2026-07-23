package com.ibrahim.inventory.team.dto;

/**
 * Summary information displayed on the OWNER
 * Team Management page.
 */
public record TeamInvitationSummaryResponse(

        long totalInvitations,

        long pendingInvitations,

        long acceptedInvitations,

        long expiredInvitations,

        long declinedInvitations,

        long cancelledInvitations,

        long adminInvitations,

        long staffInvitations
) {
}