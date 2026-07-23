package com.ibrahim.inventory.onboarding.owner.dto;

import com.ibrahim.inventory.common.enums.OwnerInvitationStatus;

import java.time.LocalDateTime;

public record OwnerInvitationActionResponse(

        Long invitationId,

        String ownerEmail,

        OwnerInvitationStatus status,

        LocalDateTime expiresAt,

        LocalDateTime cancelledAt,

        String message
) {
}