package com.ibrahim.inventory.team;

import com.ibrahim.inventory.common.enums.Role;
import com.ibrahim.inventory.common.enums.UserStatus;
import com.ibrahim.inventory.team.dto.OwnerTeamMemberResponse;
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

class OwnerTeamMemberControllerTest {

    private OwnerTeamMemberService
            ownerTeamMemberService;

    private OwnerTeamMemberController
            controller;

    @BeforeEach
    void setUp() {
        ownerTeamMemberService =
                mock(
                        OwnerTeamMemberService.class
                );

        controller =
                new OwnerTeamMemberController(
                        ownerTeamMemberService
                );
    }

    @Test
    void getMembersShouldReturn200() {

        OwnerTeamMemberResponse member =
                createMemberResponse(
                        50L,
                        "Rahman Admin",
                        "rahman@example.com",
                        Role.ADMIN,
                        UserStatus.PENDING_ACTIVATION
                );

        when(
                ownerTeamMemberService
                        .getMembers(
                                Role.ADMIN,
                                UserStatus.PENDING_ACTIVATION
                        )
        ).thenReturn(
                List.of(member)
        );

        ResponseEntity<List<OwnerTeamMemberResponse>>
                response =
                controller.getMembers(
                        Role.ADMIN,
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
                Role.ADMIN,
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
                ownerTeamMemberService
        ).getMembers(
                Role.ADMIN,
                UserStatus.PENDING_ACTIVATION
        );
    }

    @Test
    void getMembersWithoutFiltersShouldReturn200() {

        OwnerTeamMemberResponse admin =
                createMemberResponse(
                        50L,
                        "Rahman Admin",
                        "rahman@example.com",
                        Role.ADMIN,
                        UserStatus.ACTIVE
                );

        OwnerTeamMemberResponse staff =
                createMemberResponse(
                        51L,
                        "Arun Staff",
                        "arun@example.com",
                        Role.STAFF,
                        UserStatus.PENDING_ACTIVATION
                );

        when(
                ownerTeamMemberService
                        .getMembers(
                                null,
                                null
                        )
        ).thenReturn(
                List.of(
                        admin,
                        staff
                )
        );

        ResponseEntity<List<OwnerTeamMemberResponse>>
                response =
                controller.getMembers(
                        null,
                        null
                );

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
                ownerTeamMemberService
        ).getMembers(
                null,
                null
        );
    }

    @Test
    void getMemberByIdShouldReturn200() {

        OwnerTeamMemberResponse member =
                createMemberResponse(
                        50L,
                        "Rahman Admin",
                        "rahman@example.com",
                        Role.ADMIN,
                        UserStatus.ACTIVE
                );

        when(
                ownerTeamMemberService
                        .getMemberById(
                                50L
                        )
        ).thenReturn(
                member
        );

        ResponseEntity<OwnerTeamMemberResponse>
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
                "Rahman Admin",
                response.getBody()
                        .name()
        );

        assertEquals(
                4L,
                response.getBody()
                        .shopId()
        );

        verify(
                ownerTeamMemberService
        ).getMemberById(
                50L
        );
    }

    private OwnerTeamMemberResponse
    createMemberResponse(
            Long userId,
            String name,
            String email,
            Role role,
            UserStatus status
    ) {
        LocalDateTime now =
                LocalDateTime.now();

        return new OwnerTeamMemberResponse(
                userId,
                name,
                email,
                role,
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