package com.ibrahim.inventory.team;

import com.ibrahim.inventory.common.enums.Role;
import com.ibrahim.inventory.common.enums.UserStatus;
import com.ibrahim.inventory.team.dto.OwnerTeamMemberActionResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class OwnerTeamMemberLifecycleControllerTest {

    private OwnerTeamMemberLifecycleService
            lifecycleService;

    private OwnerTeamMemberLifecycleController
            controller;

    @BeforeEach
    void setUp() {
        lifecycleService =
                mock(
                        OwnerTeamMemberLifecycleService.class
                );

        controller =
                new OwnerTeamMemberLifecycleController(
                        lifecycleService
                );
    }

    @Test
    void activateMemberShouldReturn200() {

        OwnerTeamMemberActionResponse serviceResponse =
                createActionResponse(
                        UserStatus.PENDING_ACTIVATION,
                        UserStatus.ACTIVE,
                        0,
                        "Team member activated successfully."
                );

        when(
                lifecycleService.activateMember(50L)
        ).thenReturn(serviceResponse);

        ResponseEntity<OwnerTeamMemberActionResponse>
                response =
                controller.activateMember(50L);

        assertEquals(
                HttpStatus.OK,
                response.getStatusCode()
        );

        assertNotNull(response.getBody());

        assertEquals(
                50L,
                response.getBody().userId()
        );

        assertEquals(
                UserStatus.PENDING_ACTIVATION,
                response.getBody().previousStatus()
        );

        assertEquals(
                UserStatus.ACTIVE,
                response.getBody().currentStatus()
        );

        verify(
                lifecycleService
        ).activateMember(50L);
    }

    @Test
    void deactivateMemberShouldReturn200() {

        OwnerTeamMemberActionResponse serviceResponse =
                createActionResponse(
                        UserStatus.ACTIVE,
                        UserStatus.INACTIVE,
                        1,
                        "Team member deactivated successfully."
                );

        when(
                lifecycleService.deactivateMember(50L)
        ).thenReturn(serviceResponse);

        ResponseEntity<OwnerTeamMemberActionResponse>
                response =
                controller.deactivateMember(50L);

        assertEquals(
                HttpStatus.OK,
                response.getStatusCode()
        );

        assertNotNull(response.getBody());

        assertEquals(
                UserStatus.ACTIVE,
                response.getBody().previousStatus()
        );

        assertEquals(
                UserStatus.INACTIVE,
                response.getBody().currentStatus()
        );

        assertEquals(
                1,
                response.getBody().tokenVersion()
        );

        verify(
                lifecycleService
        ).deactivateMember(50L);
    }

    @Test
    void reactivateMemberShouldReturn200() {

        OwnerTeamMemberActionResponse serviceResponse =
                createActionResponse(
                        UserStatus.INACTIVE,
                        UserStatus.ACTIVE,
                        2,
                        "Team member reactivated successfully."
                );

        when(
                lifecycleService.reactivateMember(50L)
        ).thenReturn(serviceResponse);

        ResponseEntity<OwnerTeamMemberActionResponse>
                response =
                controller.reactivateMember(50L);

        assertEquals(
                HttpStatus.OK,
                response.getStatusCode()
        );

        assertNotNull(response.getBody());

        assertEquals(
                UserStatus.INACTIVE,
                response.getBody().previousStatus()
        );

        assertEquals(
                UserStatus.ACTIVE,
                response.getBody().currentStatus()
        );

        assertEquals(
                2,
                response.getBody().tokenVersion()
        );

        verify(
                lifecycleService
        ).reactivateMember(50L);
    }

    private OwnerTeamMemberActionResponse
    createActionResponse(
            UserStatus previousStatus,
            UserStatus currentStatus,
            Integer tokenVersion,
            String message
    ) {
        return new OwnerTeamMemberActionResponse(
                50L,
                "Rahman Test",
                "ibu007220@gmail.com",
                Role.ADMIN,
                previousStatus,
                currentStatus,
                4L,
                "JavaShop",
                tokenVersion,
                message
        );
    }
}