package com.ibrahim.inventory.onboarding.owner.dto;

import com.ibrahim.inventory.common.enums.OwnerInvitationStatus;
import com.ibrahim.inventory.common.enums.ShopStatus;
import com.ibrahim.inventory.common.enums.UserStatus;

import java.time.LocalDateTime;

public record OwnerInvitationAcceptedResponse(

        String ownerName,

        String ownerEmail,

        String shopName,

        OwnerInvitationStatus invitationStatus,

        UserStatus ownerStatus,

        ShopStatus shopStatus,

        LocalDateTime acceptedAt,

        String message
) {
}