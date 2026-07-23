package com.ibrahim.inventory.exception;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockHttpServletRequest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TeamInvitationExceptionHandlerTest {

    private GlobalExceptionHandler
            globalExceptionHandler;

    @BeforeEach
    void setUp() {
        globalExceptionHandler =
                new GlobalExceptionHandler();
    }

    @Test
    void badRequestShouldReturnProfessionalErrorResponse() {

        MockHttpServletRequest request =
                createRequest(
                        "/api/owner/team/invitations"
                );

        TeamInvitationException exception =
                TeamInvitationException.badRequest(
                        "Invited role is required"
                );

        ResponseEntity<ApiErrorResponse> response =
                globalExceptionHandler
                        .handleTeamInvitationException(
                                exception,
                                request
                        );

        assertEquals(
                HttpStatus.BAD_REQUEST,
                response.getStatusCode()
        );

        assertNotNull(response.getBody());

        assertEquals(
                400,
                response.getBody().getStatus()
        );

        assertEquals(
                "Bad Request",
                response.getBody().getError()
        );

        assertEquals(
                "Invited role is required",
                response.getBody().getMessage()
        );

        assertEquals(
                "/api/owner/team/invitations",
                response.getBody().getPath()
        );

        assertNotNull(
                response.getBody().getTimestamp()
        );

        assertNotNull(
                response.getBody().getFieldErrors()
        );

        assertTrue(
                response.getBody()
                        .getFieldErrors()
                        .isEmpty()
        );
    }

    @Test
    void forbiddenShouldReturn403Response() {

        MockHttpServletRequest request =
                createRequest(
                        "/api/owner/team/invitations"
                );

        TeamInvitationException exception =
                TeamInvitationException.forbidden(
                        "Only an OWNER can perform this operation"
                );

        ResponseEntity<ApiErrorResponse> response =
                globalExceptionHandler
                        .handleTeamInvitationException(
                                exception,
                                request
                        );

        assertEquals(
                HttpStatus.FORBIDDEN,
                response.getStatusCode()
        );

        assertNotNull(response.getBody());

        assertEquals(
                403,
                response.getBody().getStatus()
        );

        assertEquals(
                "Forbidden",
                response.getBody().getError()
        );

        assertEquals(
                "Only an OWNER can perform this operation",
                response.getBody().getMessage()
        );
    }

    @Test
    void notFoundShouldReturn404Response() {

        MockHttpServletRequest request =
                createRequest(
                        "/api/owner/team/members/900"
                );

        TeamInvitationException exception =
                TeamInvitationException.notFound(
                        "Requested team resource was not found"
                );

        ResponseEntity<ApiErrorResponse> response =
                globalExceptionHandler
                        .handleTeamInvitationException(
                                exception,
                                request
                        );

        assertEquals(
                HttpStatus.NOT_FOUND,
                response.getStatusCode()
        );

        assertNotNull(response.getBody());

        assertEquals(
                404,
                response.getBody().getStatus()
        );

        assertEquals(
                "Not Found",
                response.getBody().getError()
        );
    }

    @Test
    void conflictShouldReturn409Response() {

        MockHttpServletRequest request =
                createRequest(
                        "/api/owner/team/members/1/deactivate"
                );

        TeamInvitationException exception =
                TeamInvitationException.conflict(
                        "You cannot manage your own account through team management"
                );

        ResponseEntity<ApiErrorResponse> response =
                globalExceptionHandler
                        .handleTeamInvitationException(
                                exception,
                                request
                        );

        assertEquals(
                HttpStatus.CONFLICT,
                response.getStatusCode()
        );

        assertNotNull(response.getBody());

        assertEquals(
                409,
                response.getBody().getStatus()
        );

        assertEquals(
                "Conflict",
                response.getBody().getError()
        );
    }

    @Test
    void goneShouldReturn410Response() {

        MockHttpServletRequest request =
                createRequest(
                        "/api/public/team-invitations/validate"
                );

        TeamInvitationException exception =
                TeamInvitationException.gone(
                        "Team invitation has expired"
                );

        ResponseEntity<ApiErrorResponse> response =
                globalExceptionHandler
                        .handleTeamInvitationException(
                                exception,
                                request
                        );

        assertEquals(
                HttpStatus.GONE,
                response.getStatusCode()
        );

        assertNotNull(response.getBody());

        assertEquals(
                410,
                response.getBody().getStatus()
        );

        assertEquals(
                "Gone",
                response.getBody().getError()
        );

        assertEquals(
                "Team invitation has expired",
                response.getBody().getMessage()
        );
    }

    @Test
    void nullHttpStatusShouldBeRejected() {

        IllegalArgumentException exception =
                assertThrows(
                        IllegalArgumentException.class,
                        () ->
                                new TeamInvitationException(
                                        null,
                                        "Invalid error"
                                )
                );

        assertEquals(
                "HTTP status is required",
                exception.getMessage()
        );
    }

    private MockHttpServletRequest createRequest(
            String requestPath
    ) {
        MockHttpServletRequest request =
                new MockHttpServletRequest();

        request.setRequestURI(
                requestPath
        );

        return request;
    }
}