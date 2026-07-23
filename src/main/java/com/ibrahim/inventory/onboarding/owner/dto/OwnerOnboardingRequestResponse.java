package com.ibrahim.inventory.onboarding.owner.dto;

import com.ibrahim.inventory.common.enums.OwnerOnboardingRequestStatus;
import com.ibrahim.inventory.common.enums.RegistrationSource;

import java.time.LocalDateTime;

public record OwnerOnboardingRequestResponse(

        Long requestId,

        String requestReference,

        String shopName,

        String ownerName,

        String ownerEmail,

        String phone,

        String businessType,

        String address,

        String message,

        RegistrationSource registrationSource,

        OwnerOnboardingRequestStatus status,

        Long reviewedByUserId,

        String reviewedByName,

        String reviewedByEmail,

        LocalDateTime reviewedAt,

        String rejectionReason,

        LocalDateTime createdAt,

        LocalDateTime updatedAt
) {
}