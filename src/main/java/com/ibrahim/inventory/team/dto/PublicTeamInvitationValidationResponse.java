package com.ibrahim.inventory.team.dto;

import com.ibrahim.inventory.common.enums.Role;
import com.ibrahim.inventory.common.enums.TeamInvitationStatus;

import java.time.LocalDateTime;

public record PublicTeamInvitationValidationResponse(

        boolean valid,

        Long invitationId,

        String invitedName,

        String invitedEmail,

        Role invitedRole,

        String shopName,

        String invitedByName,

        TeamInvitationStatus status,

        LocalDateTime expiresAt,

        String message
) {
}