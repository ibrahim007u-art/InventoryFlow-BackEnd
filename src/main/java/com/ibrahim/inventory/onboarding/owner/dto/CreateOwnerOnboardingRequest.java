package com.ibrahim.inventory.onboarding.owner.dto;

import com.ibrahim.inventory.common.enums.RegistrationSource;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class CreateOwnerOnboardingRequest {

    @NotBlank(message = "Shop name is required")
    @Size(
            min = 2,
            max = 150,
            message = "Shop name must contain between 2 and 150 characters"
    )
    private String shopName;

    @NotBlank(message = "Owner name is required")
    @Size(
            min = 2,
            max = 100,
            message = "Owner name must contain between 2 and 100 characters"
    )
    private String ownerName;

    @NotBlank(message = "Owner email is required")
    @Email(message = "Enter a valid owner email address")
    @Size(
            max = 150,
            message = "Owner email must not exceed 150 characters"
    )
    private String ownerEmail;

    @NotBlank(message = "Phone number is required")
    @Size(
            min = 7,
            max = 20,
            message = "Phone number must contain between 7 and 20 characters"
    )
    @Pattern(
            regexp = "^[0-9+()\\-\\s]+$",
            message = "Phone number contains invalid characters"
    )
    private String phone;

    @NotBlank(message = "Business type is required")
    @Size(
            min = 2,
            max = 100,
            message = "Business type must contain between 2 and 100 characters"
    )
    private String businessType;

    @NotBlank(message = "Shop address is required")
    @Size(
            min = 5,
            max = 500,
            message = "Shop address must contain between 5 and 500 characters"
    )
    private String address;

    @Size(
            max = 1000,
            message = "Message must not exceed 1000 characters"
    )
    private String message;

    /*
     * Optional from the public form.
     *
     * When omitted, the service will use WEBSITE.
     */
    private RegistrationSource registrationSource;
}