package com.ibrahim.inventory.team;

import com.ibrahim.inventory.common.enums.Role;
import com.ibrahim.inventory.common.enums.UserStatus;
import com.ibrahim.inventory.team.dto.AdminStaffMemberResponse;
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

class AdminStaffMemberControllerTest {

    private AdminStaffMemberService
            adminStaffMemberService;

    private AdminStaffMemberController
            controller;

    @BeforeEach
    void setUp() {
        adminStaffMemberService =
                mock(
                        AdminStaffMemberService.class
                );

        controller =
                new AdminStaffMemberController(
                        adminStaffMemberService
                );
    }

    @Test
    void getMembersShouldReturn200() {

        AdminStaffMemberResponse member =
                createMemberResponse(
                        50L,
                        "Arun Staff",
                        "arun@example.com",
                        UserStatus.PENDING_ACTIVATION
                );

        when(
                adminStaffMemberService
                        .getMembers(
                                UserStatus.PENDING_ACTIVATION
                        )
        ).thenReturn(
                List.of(member)
        );

        ResponseEntity<List<AdminStaffMemberResponse>>
                response =
                controller.getMembers(
                        UserStatus.PENDING_ACTIVATION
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

        assertEquals(
                50L,
                response.getBody()
                        .getFirst()
                        .userId()
        );

        assertEquals(
                Role.STAFF,
                response.getBody()
                        .getFirst()
                        .role()
        );

        assertEquals(
                UserStatus.PENDING_ACTIVATION,
                response.getBody()
                        .getFirst()
                        .status()
        );

        verify(
                adminStaffMemberService
        ).getMembers(
                UserStatus.PENDING_ACTIVATION
        );
    }

    @Test
    void getMembersWithoutFilterShouldReturn200() {

        AdminStaffMemberResponse activeStaff =
                createMemberResponse(
                        50L,
                        "Arun Staff",
                        "arun@example.com",
                        UserStatus.ACTIVE
                );

        AdminStaffMemberResponse pendingStaff =
                createMemberResponse(
                        51L,
                        "Pending Staff",
                        "pending@example.com",
                        UserStatus.PENDING_ACTIVATION
                );

        when(
                adminStaffMemberService
                        .getMembers(null)
        ).thenReturn(
                List.of(
                        activeStaff,
                        pendingStaff
                )
        );

        ResponseEntity<List<AdminStaffMemberResponse>>
                response =
                controller.getMembers(null);

        assertEquals(
                HttpStatus.OK,
                response.getStatusCode()
        );

        assertNotNull(
                response.getBody()
        );

        assertEquals(
                2,
                response.getBody().size()
        );

        verify(
                adminStaffMemberService
        ).getMembers(null);
    }

    @Test
    void getMemberByIdShouldReturn200() {

        AdminStaffMemberResponse member =
                createMemberResponse(
                        50L,
                        "Arun Staff",
                        "arun@example.com",
                        UserStatus.ACTIVE
                );

        when(
                adminStaffMemberService
                        .getMemberById(
                                50L
                        )
        ).thenReturn(
                member
        );

        ResponseEntity<AdminStaffMemberResponse>
                response =
                controller.getMemberById(
                        50L
                );

        assertEquals(
                HttpStatus.OK,
                response.getStatusCode()
        );

        assertNotNull(
                response.getBody()
        );

        assertEquals(
                50L,
                response.getBody()
                        .userId()
        );

        assertEquals(
                "Arun Staff",
                response.getBody()
                        .name()
        );

        assertEquals(
                Role.STAFF,
                response.getBody()
                        .role()
        );

        assertEquals(
                4L,
                response.getBody()
                        .shopId()
        );

        verify(
                adminStaffMemberService
        ).getMemberById(
                50L
        );
    }

    private AdminStaffMemberResponse
    createMemberResponse(
            Long userId,
            String name,
            String email,
            UserStatus status
    ) {
        LocalDateTime now =
                LocalDateTime.now();

        return new AdminStaffMemberResponse(
                userId,
                name,
                email,
                Role.STAFF,
                status,
                4L,
                "JavaShop",
                0,
                0,
                null,
                now.minusDays(2),
                null,
                now.minusDays(3),
                now.minusDays(1)
        );
    }
}