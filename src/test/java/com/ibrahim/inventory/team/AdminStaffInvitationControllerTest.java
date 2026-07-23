package com.ibrahim.inventory.team;

import com.ibrahim.inventory.common.enums.Role;
import com.ibrahim.inventory.common.enums.TeamInvitationStatus;
import com.ibrahim.inventory.team.dto.CreateAdminStaffInvitationRequest;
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

class AdminStaffInvitationControllerTest {

    private AdminStaffInvitationService
            adminStaffInvitationService;

    private AdminStaffInvitationController
            controller;

    @BeforeEach
    void setUp() {
        adminStaffInvitationService =
                mock(
                        AdminStaffInvitationService.class
                );

        controller =
                new AdminStaffInvitationController(
                        adminStaffInvitationService
                );
    }

    @Test
    void createInvitationShouldReturn201() {

        CreateAdminStaffInvitationRequest request =
                new CreateAdminStaffInvitationRequest(
                        "Arun Staff",
                        "arun.staff@example.com",
                        "Welcome to the team."
                );

        LocalDateTime expiresAt =
                LocalDateTime.now()
                        .plusHours(72);

        TeamInvitationActionResponse serviceResponse =
                createActionResponse(
                        TeamInvitationStatus.PENDING,
                        expiresAt,
                        null,
                        "STAFF invitation sent successfully."
                );

        when(
                adminStaffInvitationService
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

        assertEquals(
                Role.STAFF,
                response.getBody()
                        .invitedRole()
        );

        assertEquals(
                TeamInvitationStatus.PENDING,
                response.getBody()
                        .status()
        );

        assertEquals(
                "STAFF invitation sent successfully.",
                response.getBody()
                        .message()
        );

        verify(
                adminStaffInvitationService
        ).createInvitation(request);
    }

    @Test
    void getInvitationsWithoutFilterShouldReturn200() {

        TeamInvitationResponse invitationResponse =
                createInvitationResponse(
                        TeamInvitationStatus.PENDING
                );

        when(
                adminStaffInvitationService
                        .getInvitations(null)
        ).thenReturn(
                List.of(invitationResponse)
        );

        ResponseEntity<List<TeamInvitationResponse>>
                response =
                controller.getInvitations(null);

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

        assertEquals(
                Role.STAFF,
                response.getBody()
                        .getFirst()
                        .invitedRole()
        );

        verify(
                adminStaffInvitationService
        ).getInvitations(null);
    }

    @Test
    void getInvitationsWithStatusFilterShouldReturn200() {

        TeamInvitationResponse invitationResponse =
                createInvitationResponse(
                        TeamInvitationStatus.ACCEPTED
                );

        when(
                adminStaffInvitationService
                        .getInvitations(
                                TeamInvitationStatus.ACCEPTED
                        )
        ).thenReturn(
                List.of(invitationResponse)
        );

        ResponseEntity<List<TeamInvitationResponse>>
                response =
                controller.getInvitations(
                        TeamInvitationStatus.ACCEPTED
                );

        assertEquals(
                HttpStatus.OK,
                response.getStatusCode()
        );

        assertNotNull(
                response.getBody()
        );

        assertEquals(
                TeamInvitationStatus.ACCEPTED,
                response.getBody()
                        .getFirst()
                        .status()
        );

        verify(
                adminStaffInvitationService
        ).getInvitations(
                TeamInvitationStatus.ACCEPTED
        );
    }

    @Test
    void getInvitationSummaryShouldReturn200() {

        TeamInvitationSummaryResponse serviceResponse =
                new TeamInvitationSummaryResponse(
                        10L,
                        2L,
                        3L,
                        1L,
                        2L,
                        2L,
                        0L,
                        10L
                );

        when(
                adminStaffInvitationService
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
                10L,
                response.getBody()
                        .totalInvitations()
        );

        assertEquals(
                0L,
                response.getBody()
                        .adminInvitations()
        );

        assertEquals(
                10L,
                response.getBody()
                        .staffInvitations()
        );

        verify(
                adminStaffInvitationService
        ).getInvitationSummary();
    }

    @Test
    void getInvitationByIdShouldReturn200() {

        TeamInvitationResponse serviceResponse =
                createInvitationResponse(
                        TeamInvitationStatus.PENDING
                );

        when(
                adminStaffInvitationService
                        .getInvitationById(100L)
        ).thenReturn(
                serviceResponse
        );

        ResponseEntity<TeamInvitationResponse>
                response =
                controller.getInvitationById(100L);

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

        assertEquals(
                Role.STAFF,
                response.getBody()
                        .invitedRole()
        );

        verify(
                adminStaffInvitationService
        ).getInvitationById(100L);
    }

    @Test
    void resendInvitationShouldReturn200() {

        LocalDateTime renewedExpiry =
                LocalDateTime.now()
                        .plusHours(72);

        TeamInvitationActionResponse serviceResponse =
                createActionResponse(
                        TeamInvitationStatus.PENDING,
                        renewedExpiry,
                        null,
                        "STAFF invitation resent successfully."
                );

        when(
                adminStaffInvitationService
                        .resendInvitation(100L)
        ).thenReturn(
                serviceResponse
        );

        ResponseEntity<TeamInvitationActionResponse>
                response =
                controller.resendInvitation(100L);

        assertEquals(
                HttpStatus.OK,
                response.getStatusCode()
        );

        assertNotNull(
                response.getBody()
        );

        assertEquals(
                TeamInvitationStatus.PENDING,
                response.getBody().status()
        );

        assertEquals(
                "STAFF invitation resent successfully.",
                response.getBody().message()
        );

        verify(
                adminStaffInvitationService
        ).resendInvitation(100L);
    }

    @Test
    void cancelInvitationShouldReturn200() {

        LocalDateTime cancelledAt =
                LocalDateTime.now();

        TeamInvitationActionResponse serviceResponse =
                createActionResponse(
                        TeamInvitationStatus.CANCELLED,
                        LocalDateTime.now()
                                .plusHours(72),
                        cancelledAt,
                        "STAFF invitation cancelled successfully."
                );

        when(
                adminStaffInvitationService
                        .cancelInvitation(100L)
        ).thenReturn(
                serviceResponse
        );

        ResponseEntity<TeamInvitationActionResponse>
                response =
                controller.cancelInvitation(100L);

        assertEquals(
                HttpStatus.OK,
                response.getStatusCode()
        );

        assertNotNull(
                response.getBody()
        );

        assertEquals(
                TeamInvitationStatus.CANCELLED,
                response.getBody().status()
        );

        assertNotNull(
                response.getBody()
                        .cancelledAt()
        );

        assertEquals(
                "STAFF invitation cancelled successfully.",
                response.getBody().message()
        );

        verify(
                adminStaffInvitationService
        ).cancelInvitation(100L);
    }

    private TeamInvitationActionResponse
    createActionResponse(
            TeamInvitationStatus status,
            LocalDateTime expiresAt,
            LocalDateTime cancelledAt,
            String message
    ) {
        return new TeamInvitationActionResponse(
                100L,
                4L,
                "JavaShop",
                "Arun Staff",
                "arun.staff@example.com",
                Role.STAFF,
                status,
                expiresAt,
                cancelledAt,
                message
        );
    }

    private TeamInvitationResponse
    createInvitationResponse(
            TeamInvitationStatus status
    ) {
        LocalDateTime now =
                LocalDateTime.now();

        return new TeamInvitationResponse(
                100L,
                4L,
                "JavaShop",
                "Arun Staff",
                "arun.staff@example.com",
                Role.STAFF,
                status,
                "Welcome to the team.",
                now.plusHours(72),
                status == TeamInvitationStatus.ACCEPTED
                        ? now
                        : null,
                null,
                null,
                29L,
                "Shop Admin",
                "admin@example.com",
                Role.ADMIN,
                null,
                null,
                null,
                null,
                null,
                now.minusHours(1),
                now
        );
    }
}