package com.ibrahim.inventory.team.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class DeclineTeamInvitationRequest {

    @NotBlank(
            message = "Invitation token is required"
    )
    private String token;
}