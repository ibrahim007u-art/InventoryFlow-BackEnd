package com.ibrahim.inventory.team;

import com.ibrahim.inventory.common.enums.Role;
import com.ibrahim.inventory.common.enums.TeamInvitationStatus;
import com.ibrahim.inventory.team.dto.PublicTeamInvitationValidationResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class PublicTeamInvitationControllerTest {

    private PublicTeamInvitationService
            publicTeamInvitationService;

    private TeamInvitationAcceptanceService
            teamInvitationAcceptanceService;

    private TeamInvitationDeclineService
            teamInvitationDeclineService;

    private PublicTeamInvitationController
            controller;

    @BeforeEach
    void setUp() {
        publicTeamInvitationService =
                mock(
                        PublicTeamInvitationService.class
                );

        teamInvitationAcceptanceService =
                mock(
                        TeamInvitationAcceptanceService.class
                );
        teamInvitationDeclineService =
                mock(
                        TeamInvitationDeclineService.class
                );


        controller =
                new PublicTeamInvitationController(
                        publicTeamInvitationService,
                        teamInvitationAcceptanceService,
                        teamInvitationDeclineService
                );
    }

    @Test
    void validateInvitationShouldReturn200() {

        LocalDateTime expiresAt =
                LocalDateTime.now()
                        .plusHours(72);

        PublicTeamInvitationValidationResponse
                serviceResponse =
                new PublicTeamInvitationValidationResponse(
                        true,
                        100L,
                        "Rahman",
                        "rahman@example.com",
                        Role.ADMIN,
                        "JavaShop",
                        "JavaIbu",
                        TeamInvitationStatus.PENDING,
                        expiresAt,
                        "Team invitation is valid."
                );

        when(
                publicTeamInvitationService
                        .validateInvitation(
                                "raw-team-token"
                        )
        ).thenReturn(
                serviceResponse
        );

        ResponseEntity<PublicTeamInvitationValidationResponse>
                response =
                controller.validateInvitation(
                        "raw-team-token"
                );

        assertEquals(
                HttpStatus.OK,
                response.getStatusCode()
        );

        assertNotNull(
                response.getBody()
        );

        assertEquals(
                true,
                response.getBody().valid()
        );

        assertEquals(
                100L,
                response.getBody()
                        .invitationId()
        );

        assertEquals(
                "Rahman",
                response.getBody()
                        .invitedName()
        );

        assertEquals(
                "rahman@example.com",
                response.getBody()
                        .invitedEmail()
        );

        assertEquals(
                Role.ADMIN,
                response.getBody()
                        .invitedRole()
        );

        assertEquals(
                "JavaShop",
                response.getBody()
                        .shopName()
        );

        assertEquals(
                "JavaIbu",
                response.getBody()
                        .invitedByName()
        );

        assertEquals(
                TeamInvitationStatus.PENDING,
                response.getBody()
                        .status()
        );

        assertEquals(
                expiresAt,
                response.getBody()
                        .expiresAt()
        );

        assertEquals(
                "Team invitation is valid.",
                response.getBody()
                        .message()
        );

        verify(
                publicTeamInvitationService
        ).validateInvitation(
                "raw-team-token"
        );
    }
}