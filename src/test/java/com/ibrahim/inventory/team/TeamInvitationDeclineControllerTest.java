package com.ibrahim.inventory.team;

import com.ibrahim.inventory.common.enums.Role;
import com.ibrahim.inventory.common.enums.TeamInvitationStatus;
import com.ibrahim.inventory.team.dto.DeclineTeamInvitationRequest;
import com.ibrahim.inventory.team.dto.TeamInvitationDeclinedResponse;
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

class TeamInvitationDeclineControllerTest {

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
    void declineInvitationShouldReturn200() {

        DeclineTeamInvitationRequest request =
                new DeclineTeamInvitationRequest(
                        "raw-decline-token"
                );

        LocalDateTime declinedAt =
                LocalDateTime.now();

        TeamInvitationDeclinedResponse serviceResponse =
                new TeamInvitationDeclinedResponse(
                        100L,
                        "Rahman",
                        "rahman@example.com",
                        Role.ADMIN,
                        "JavaShop",
                        TeamInvitationStatus.DECLINED,
                        declinedAt,
                        "Team invitation declined successfully."
                );

        when(
                teamInvitationDeclineService
                        .declineInvitation(request)
        ).thenReturn(
                serviceResponse
        );

        ResponseEntity<TeamInvitationDeclinedResponse>
                response =
                controller.declineInvitation(
                        request
                );

        assertEquals(
                HttpStatus.OK,
                response.getStatusCode()
        );

        assertNotNull(
                response.getBody()
        );

        assertEquals(
                100L,
                response.getBody()
                        .invitationId()
        );

        assertEquals(
                TeamInvitationStatus.DECLINED,
                response.getBody()
                        .status()
        );

        assertEquals(
                declinedAt,
                response.getBody()
                        .declinedAt()
        );

        assertEquals(
                "Team invitation declined successfully.",
                response.getBody()
                        .message()
        );

        verify(
                teamInvitationDeclineService
        ).declineInvitation(request);
    }
}