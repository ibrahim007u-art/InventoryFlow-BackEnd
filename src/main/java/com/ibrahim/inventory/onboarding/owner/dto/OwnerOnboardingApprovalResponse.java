package com.ibrahim.inventory.onboarding.owner.dto;

import com.ibrahim.inventory.common.enums.OwnerInvitationStatus;
import com.ibrahim.inventory.common.enums.OwnerOnboardingRequestStatus;
import com.ibrahim.inventory.common.enums.ShopStatus;
import com.ibrahim.inventory.common.enums.UserStatus;

import java.time.LocalDateTime;

public record OwnerOnboardingApprovalResponse(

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

        Long invitationId,

        OwnerInvitationStatus invitationStatus,

        LocalDateTime invitationExpiresAt,

        String message
) {
}