package com.ibrahim.inventory.onboarding.owner.dto;

import java.time.LocalDateTime;

public record OwnerInvitationValidationResponse(

        boolean valid,

        String ownerName,

        String ownerEmail,

        String shopName,

        LocalDateTime expiresAt,

        String message
) {
}