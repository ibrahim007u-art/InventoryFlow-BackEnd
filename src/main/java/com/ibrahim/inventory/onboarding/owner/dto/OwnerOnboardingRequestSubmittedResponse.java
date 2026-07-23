package com.ibrahim.inventory.onboarding.owner.dto;

import com.ibrahim.inventory.common.enums.OwnerOnboardingRequestStatus;

import java.time.LocalDateTime;

public record OwnerOnboardingRequestSubmittedResponse(

        String requestReference,

        OwnerOnboardingRequestStatus status,

        String message,

        LocalDateTime submittedAt
) {
}