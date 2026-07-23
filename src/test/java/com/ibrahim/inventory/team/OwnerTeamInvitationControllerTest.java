package com.ibrahim.inventory.team;

import com.ibrahim.inventory.common.enums.Role;
import com.ibrahim.inventory.common.enums.TeamInvitationStatus;
import com.ibrahim.inventory.team.dto.CreateTeamInvitationRequest;
import com.ibrahim.inventory.team.dto.TeamInvitationActionResponse;
import com.ibrahim.inventory.team.dto.TeamInvitationResponse;
import com.ibrahim.inventory.team.dto.TeamInvitationSummaryResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class OwnerTeamInvitationControllerTest {

    private OwnerTeamInvitationService
            ownerTeamInvitationService;

    private OwnerTeamInvitationController
            controller;

    @BeforeEach
    void setUp() {
        ownerTeamInvitationService =
                mock(
                        OwnerTeamInvitationService.class
                );

        controller =
                new OwnerTeamInvitationController(
                        ownerTeamInvitationService
                );
    }

    @Test
    void createInvitationShouldReturn201Created() {

        CreateTeamInvitationRequest request =
                new CreateTeamInvitationRequest(
                        "Rahman",
                        "rahman@example.com",
                        "ADMIN",
                        "Welcome to JavaShop."
                );

        TeamInvitationActionResponse serviceResponse =
                createActionResponse(
                        TeamInvitationStatus.PENDING,
                        "ADMIN invitation sent successfully."
                );

        when(
                ownerTeamInvitationService
                        .createInvitation(request)
        ).thenReturn(
                serviceResponse
        );

        ResponseEntity<TeamInvitationActionResponse>
                response =
                controller.createInvitation(request);

        assertEquals(
                HttpStatus.CREATED,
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

        verify(
                ownerTeamInvitationService
        ).createInvitation(request);
    }

    @Test
    void getInvitationsShouldReturn200() {

        TeamInvitationResponse invitation =
                createInvitationResponse();

        when(
                ownerTeamInvitationService
                        .getInvitations(
                                TeamInvitationStatus.PENDING,
                                Role.ADMIN
                        )
        ).thenReturn(
                List.of(invitation)
        );

        ResponseEntity<List<TeamInvitationResponse>>
                response =
                controller.getInvitations(
                        TeamInvitationStatus.PENDING,
                        Role.ADMIN
                );

        assertEquals(
                HttpStatus.OK,
                response.getStatusCode()
        );

        assertNotNull(
                response.getBody()
        );

        assertEquals(
                1,
                response.getBody().size()
        );

        verify(
                ownerTeamInvitationService
        ).getInvitations(
                TeamInvitationStatus.PENDING,
                Role.ADMIN
        );
    }

    @Test
    void getInvitationByIdShouldReturn200() {

        TeamInvitationResponse invitation =
                createInvitationResponse();

        when(
                ownerTeamInvitationService
                        .getInvitationById(
                                100L
                        )
        ).thenReturn(
                invitation
        );

        ResponseEntity<TeamInvitationResponse>
                response =
                controller.getInvitationById(
                        100L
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
                response.getBody().id()
        );

        verify(
                ownerTeamInvitationService
        ).getInvitationById(
                100L
        );
    }

    @Test
    void getInvitationSummaryShouldReturn200() {

        TeamInvitationSummaryResponse serviceResponse =
                new TeamInvitationSummaryResponse(
                        12L,
                        3L,
                        4L,
                        2L,
                        1L,
                        2L,
                        5L,
                        7L
                );

        when(
                ownerTeamInvitationService
                        .getInvitationSummary()
        ).thenReturn(
                serviceResponse
        );

        ResponseEntity<TeamInvitationSummaryResponse>
                response =
                controller.getInvitationSummary();

        assertEquals(
                HttpStatus.OK,
                response.getStatusCode()
        );

        assertNotNull(
                response.getBody()
        );

        assertEquals(
                12L,
                response.getBody()
                        .totalInvitations()
        );

        verify(
                ownerTeamInvitationService
        ).getInvitationSummary();
    }

    @Test
    void resendInvitationShouldReturn200() {

        TeamInvitationActionResponse serviceResponse =
                createActionResponse(
                        TeamInvitationStatus.PENDING,
                        "ADMIN invitation resent successfully."
                );

        when(
                ownerTeamInvitationService
                        .resendInvitation(
                                100L
                        )
        ).thenReturn(
                serviceResponse
        );

        ResponseEntity<TeamInvitationActionResponse>
                response =
                controller.resendInvitation(
                        100L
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
                TeamInvitationStatus.PENDING,
                response.getBody()
                        .status()
        );

        assertEquals(
                "ADMIN invitation resent successfully.",
                response.getBody()
                        .message()
        );

        verify(
                ownerTeamInvitationService
        ).resendInvitation(
                100L
        );
    }

    @Test
    void cancelInvitationShouldReturn200() {

        LocalDateTime cancelledAt =
                LocalDateTime.now();

        TeamInvitationActionResponse serviceResponse =
                new TeamInvitationActionResponse(
                        100L,
                        10L,
                        "JavaShop",
                        "Rahman",
                        "rahman@example.com",
                        Role.ADMIN,
                        TeamInvitationStatus.CANCELLED,
                        LocalDateTime.now()
                                .plusHours(24),
                        cancelledAt,
                        "Team invitation cancelled successfully."
                );

        when(
                ownerTeamInvitationService
                        .cancelInvitation(
                                100L
                        )
        ).thenReturn(
                serviceResponse
        );

        ResponseEntity<TeamInvitationActionResponse>
                response =
                controller.cancelInvitation(
                        100L
                );

        assertEquals(
                HttpStatus.OK,
                response.getStatusCode()
        );

        assertNotNull(
                response.getBody()
        );

        assertEquals(
                TeamInvitationStatus.CANCELLED,
                response.getBody()
                        .status()
        );

        assertEquals(
                cancelledAt,
                response.getBody()
                        .cancelledAt()
        );

        assertEquals(
                "Team invitation cancelled successfully.",
                response.getBody()
                        .message()
        );

        verify(
                ownerTeamInvitationService
        ).cancelInvitation(
                100L
        );
    }

    private TeamInvitationActionResponse
    createActionResponse(
            TeamInvitationStatus status,
            String message
    ) {
        return new TeamInvitationActionResponse(
                100L,
                10L,
                "JavaShop",
                "Rahman",
                "rahman@example.com",
                Role.ADMIN,
                status,
                LocalDateTime.now()
                        .plusHours(72),
                status
                        == TeamInvitationStatus.CANCELLED
                        ? LocalDateTime.now()
                        : null,
                message
        );
    }

    private TeamInvitationResponse
    createInvitationResponse() {

        LocalDateTime createdAt =
                LocalDateTime.now();

        return new TeamInvitationResponse(
                100L,
                10L,
                "JavaShop",
                "Rahman",
                "rahman@example.com",
                Role.ADMIN,
                TeamInvitationStatus.PENDING,
                "Welcome to JavaShop.",
                LocalDateTime.now()
                        .plusHours(72),
                null,
                null,
                null,
                1L,
                "JavaIbu",
                "owner@example.com",
                Role.OWNER,
                null,
                null,
                null,
                null,
                null,
                createdAt,
                createdAt
        );
    }
}