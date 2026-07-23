package com.ibrahim.inventory.onboarding.owner.dto;

import com.ibrahim.inventory.common.enums.OwnerInvitationStatus;
import com.ibrahim.inventory.common.enums.ShopStatus;
import com.ibrahim.inventory.common.enums.UserStatus;

import java.time.LocalDateTime;

public record OwnerActivationResponse(

        Long invitationId,

        OwnerInvitationStatus invitationStatus,

        Long shopId,

        String shopName,

        ShopStatus shopStatus,

        Long ownerUserId,

        String ownerName,

        String ownerEmail,

        UserStatus ownerStatus,

        LocalDateTime activatedAt,

        String message
) {
}