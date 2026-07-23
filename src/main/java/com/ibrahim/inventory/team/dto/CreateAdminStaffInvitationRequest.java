package com.ibrahim.inventory.team.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.ibrahim.inventory.exception.TeamInvitationException;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class CreateAdminStaffInvitationRequest {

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
     * Optional message included in the STAFF
     * invitation email.
     */
    @Size(
            max = 500,
            message = "Invitation message must not exceed 500 characters"
    )
    private String message;

    /**
     * Rejects role-escalation attempts.
     *
     * ADMIN invitation role is assigned only by the
     * backend and must never come from the frontend.
     */
    @JsonProperty("role")
    public void rejectRoleProperty(
            String ignoredRole
    ) {
        throw TeamInvitationException.badRequest(
                "ADMIN invitation role is assigned by the backend and must not be provided"
        );
    }
}