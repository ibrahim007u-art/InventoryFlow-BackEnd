package com.ibrahim.inventory.team.dto;

import com.ibrahim.inventory.common.enums.Role;
import com.ibrahim.inventory.common.enums.TeamInvitationStatus;

import java.time.LocalDateTime;

public record TeamInvitationDeclinedResponse(

        Long invitationId,

        String invitedName,

        String invitedEmail,

        Role invitedRole,

        String shopName,

        TeamInvitationStatus status,

        LocalDateTime declinedAt,

        String message
) {
}