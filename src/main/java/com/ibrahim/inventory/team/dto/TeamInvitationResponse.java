package com.ibrahim.inventory.team.dto;

import com.ibrahim.inventory.common.enums.Role;
import com.ibrahim.inventory.common.enums.TeamInvitationStatus;
import com.ibrahim.inventory.common.enums.UserStatus;

import java.time.LocalDateTime;

/**
 * Complete invitation response used for:
 *
 * - OWNER invitation list
 * - OWNER invitation details
 * - ADMIN invitation list later
 * - ADMIN invitation details later
 */
public record TeamInvitationResponse(

        Long id,

        Long shopId,

        String shopName,

        String invitedName,

        String invitedEmail,

        Role invitedRole,

        TeamInvitationStatus status,

        String message,

        LocalDateTime expiresAt,

        LocalDateTime acceptedAt,

        LocalDateTime declinedAt,

        LocalDateTime cancelledAt,

        Long invitedByUserId,

        String invitedByName,

        String invitedByEmail,

        Role invitedByRole,

        Long createdUserId,

        String createdUserName,

        String createdUserEmail,

        Role createdUserRole,

        UserStatus createdUserStatus,

        LocalDateTime createdAt,

        LocalDateTime updatedAt
) {
}