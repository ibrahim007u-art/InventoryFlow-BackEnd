package com.ibrahim.inventory.onboarding.owner.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class RejectOwnerOnboardingRequest {

    @NotBlank(
            message = "Rejection reason is required"
    )
    @Size(
            min = 5,
            max = 500,
            message = "Rejection reason must contain between 5 and 500 characters"
    )
    private String rejectionReason;
}