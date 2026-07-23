package com.ibrahim.inventory.team.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class CreateTeamInvitationRequest {

    @NotBlank(
            message = "Invited user name is required"
    )
    @Size(
            min = 2,
            max = 100,
            message = "Invited user name must be between 2 and 100 characters"
    )
    private String name;

    @NotBlank(
            message = "Invited user email is required"
    )
    @Email(
            message = "Invited user email format is invalid"
    )
    @Size(
            max = 150,
            message = "Invited user email must not exceed 150 characters"
    )
    private String email;

    /**
     * OWNER may submit only ADMIN or STAFF.
     *
     * This regex performs DTO-level validation.
     * TeamInvitationPermissionService performs the
     * final backend authorization validation.
     */
    @NotBlank(
            message = "Invited role is required"
    )
    @Pattern(
            regexp = "^(?i)(ADMIN|STAFF)$",
            message = "Invited role must be ADMIN or STAFF"
    )
    private String role;

    /**
     * Optional message included in the invitation email.
     */
    @Size(
            max = 500,
            message = "Invitation message must not exceed 500 characters"
    )
    private String message;
}