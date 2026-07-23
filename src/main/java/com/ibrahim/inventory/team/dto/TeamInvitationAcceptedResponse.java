package com.ibrahim.inventory.team.dto;

import com.ibrahim.inventory.common.enums.Role;
import com.ibrahim.inventory.common.enums.TeamInvitationStatus;
import com.ibrahim.inventory.common.enums.UserStatus;

import java.time.LocalDateTime;

public record TeamInvitationAcceptedResponse(

        Long invitationId,

        Long userId,

        String name,

        String email,

        Role role,

        UserStatus userStatus,

        Long shopId,

        String shopName,

        TeamInvitationStatus invitationStatus,

        LocalDateTime acceptedAt,

        String message
) {
}