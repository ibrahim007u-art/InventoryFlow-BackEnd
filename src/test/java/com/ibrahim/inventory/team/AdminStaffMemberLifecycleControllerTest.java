package com.ibrahim.inventory.team;

import com.ibrahim.inventory.common.enums.Role;
import com.ibrahim.inventory.common.enums.UserStatus;
import com.ibrahim.inventory.team.dto.AdminStaffMemberActionResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AdminStaffMemberLifecycleControllerTest {

    private AdminStaffMemberLifecycleService
            lifecycleService;

    private AdminStaffMemberLifecycleController
            controller;

    @BeforeEach
    void setUp() {
        lifecycleService =
                mock(
                        AdminStaffMemberLifecycleService.class
                );

        controller =
                new AdminStaffMemberLifecycleController(
                        lifecycleService
                );
    }

    @Test
    void activateMemberShouldReturn200() {

        AdminStaffMemberActionResponse serviceResponse =
                createActionResponse(
                        UserStatus.PENDING_ACTIVATION,
                        UserStatus.ACTIVE,
                        0,
                        "STAFF member activated successfully."
                );

        when(
                lifecycleService.activateMember(50L)
        ).thenReturn(serviceResponse);

        ResponseEntity<AdminStaffMemberActionResponse>
                response =
                controller.activateMember(50L);

        assertEquals(
                HttpStatus.OK,
                response.getStatusCode()
        );

        assertNotNull(
                response.getBody()
        );

        assertEquals(
                50L,
                response.getBody().userId()
        );

        assertEquals(
                Role.STAFF,
                response.getBody().role()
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

        AdminStaffMemberActionResponse serviceResponse =
                createActionResponse(
                        UserStatus.ACTIVE,
                        UserStatus.INACTIVE,
                        1,
                        "STAFF member deactivated successfully."
                );

        when(
                lifecycleService.deactivateMember(50L)
        ).thenReturn(serviceResponse);

        ResponseEntity<AdminStaffMemberActionResponse>
                response =
                controller.deactivateMember(50L);

        assertEquals(
                HttpStatus.OK,
                response.getStatusCode()
        );

        assertNotNull(
                response.getBody()
        );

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

        AdminStaffMemberActionResponse serviceResponse =
                createActionResponse(
                        UserStatus.INACTIVE,
                        UserStatus.ACTIVE,
                        2,
                        "STAFF member reactivated successfully."
                );

        when(
                lifecycleService.reactivateMember(50L)
        ).thenReturn(serviceResponse);

        ResponseEntity<AdminStaffMemberActionResponse>
                response =
                controller.reactivateMember(50L);

        assertEquals(
                HttpStatus.OK,
                response.getStatusCode()
        );

        assertNotNull(
                response.getBody()
        );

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

    private AdminStaffMemberActionResponse
    createActionResponse(
            UserStatus previousStatus,
            UserStatus currentStatus,
            Integer tokenVersion,
            String message
    ) {
        return new AdminStaffMemberActionResponse(
                50L,
                "Arun Staff",
                "arun@example.com",
                Role.STAFF,
                previousStatus,
                currentStatus,
                4L,
                "JavaShop",
                tokenVersion,
                message
        );
    }
}