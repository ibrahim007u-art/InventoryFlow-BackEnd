package com.ibrahim.inventory.team.dto;

import com.ibrahim.inventory.common.enums.Role;
import com.ibrahim.inventory.common.enums.TeamInvitationStatus;

import java.time.LocalDateTime;

/**
 * Compact response returned after invitation actions:
 *
 * - creation
 * - resend
 * - cancellation
 */
public record TeamInvitationActionResponse(

        Long invitationId,

        Long shopId,

        String shopName,

        String invitedName,

        String invitedEmail,

        Role invitedRole,

        TeamInvitationStatus status,

        LocalDateTime expiresAt,

        LocalDateTime cancelledAt,

        String message
) {
}