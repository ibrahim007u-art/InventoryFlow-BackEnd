package com.ibrahim.inventory.onboarding.owner.dto;

import com.ibrahim.inventory.common.enums.OwnerInvitationStatus;
import com.ibrahim.inventory.common.enums.OwnerOnboardingRequestStatus;
import com.ibrahim.inventory.common.enums.ShopStatus;
import com.ibrahim.inventory.common.enums.UserStatus;

import java.time.LocalDateTime;

public record OwnerInvitationResponse(

        Long invitationId,

        Long requestId,

        String requestReference,

        OwnerOnboardingRequestStatus requestStatus,

        Long shopId,

        String shopName,

        ShopStatus shopStatus,

        Long ownerUserId,

        String ownerName,

        String ownerEmail,

        UserStatus ownerStatus,

        OwnerInvitationStatus invitationStatus,

        LocalDateTime expiresAt,

        LocalDateTime acceptedAt,

        LocalDateTime declinedAt,

        LocalDateTime cancelledAt,

        Long createdByUserId,

        String createdByName,

        String createdByEmail,

        LocalDateTime createdAt,

        LocalDateTime updatedAt
) {
}