package com.ibrahim.inventory.team;

import com.ibrahim.inventory.common.enums.Role;
import com.ibrahim.inventory.common.enums.ShopStatus;
import com.ibrahim.inventory.common.enums.UserStatus;
import com.ibrahim.inventory.entity.Shop;
import com.ibrahim.inventory.exception.TeamInvitationException;
import com.ibrahim.inventory.team.dto.AdminStaffMemberResponse;
import com.ibrahim.inventory.user.AppUser;
import com.ibrahim.inventory.user.AppUserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AdminStaffMemberServiceTest {

    private AppUserRepository
            appUserRepository;

    private TeamInvitationPermissionService
            permissionService;

    private AdminStaffMemberService
            service;

    private Shop shop;

    private AppUser admin;

    private TeamInvitationPermissionService.ManagerContext
            adminContext;

    @BeforeEach
    void setUp() {
        appUserRepository =
                mock(
                        AppUserRepository.class
                );

        permissionService =
                mock(
                        TeamInvitationPermissionService.class
                );

        service =
                new AdminStaffMemberService(
                        appUserRepository,
                        permissionService
                );

        shop =
                createShop(
                        10L,
                        "JavaShop"
                );

        admin =
                createUser(
                        2L,
                        "Rahman Admin",
                        "admin@example.com",
                        Role.ADMIN,
                        UserStatus.ACTIVE,
                        shop
                );

        adminContext =
                new TeamInvitationPermissionService
                        .ManagerContext(
                        admin,
                        shop
                );
    }

    @Test
    void adminShouldListStaffFromOwnShop() {

        AppUser activeStaff =
                createUser(
                        3L,
                        "Arun Staff",
                        "arun@example.com",
                        Role.STAFF,
                        UserStatus.ACTIVE,
                        shop
                );

        AppUser pendingStaff =
                createUser(
                        4L,
                        "Pending Staff",
                        "pending@example.com",
                        Role.STAFF,
                        UserStatus.PENDING_ACTIVATION,
                        shop
                );

        when(
                permissionService.requireAdmin()
        ).thenReturn(
                adminContext
        );

        when(
                appUserRepository
                        .findAdminManageableStaffMembers(
                                10L,
                                Role.STAFF,
                                null
                        )
        ).thenReturn(
                List.of(
                        activeStaff,
                        pendingStaff
                )
        );

        List<AdminStaffMemberResponse> responses =
                service.getMembers(null);

        assertEquals(
                2,
                responses.size()
        );

        assertEquals(
                Role.STAFF,
                responses.get(0).role()
        );

        assertEquals(
                Role.STAFF,
                responses.get(1).role()
        );

        assertEquals(
                10L,
                responses.getFirst().shopId()
        );

        verify(
                appUserRepository
        ).findAdminManageableStaffMembers(
                10L,
                Role.STAFF,
                null
        );
    }

    @Test
    void adminShouldFilterStaffByStatus() {

        AppUser pendingStaff =
                createUser(
                        4L,
                        "Pending Staff",
                        "pending@example.com",
                        Role.STAFF,
                        UserStatus.PENDING_ACTIVATION,
                        shop
                );

        when(
                permissionService.requireAdmin()
        ).thenReturn(
                adminContext
        );

        when(
                appUserRepository
                        .findAdminManageableStaffMembers(
                                10L,
                                Role.STAFF,
                                UserStatus.PENDING_ACTIVATION
                        )
        ).thenReturn(
                List.of(
                        pendingStaff
                )
        );

        List<AdminStaffMemberResponse> responses =
                service.getMembers(
                        UserStatus.PENDING_ACTIVATION
                );

        assertEquals(
                1,
                responses.size()
        );

        assertEquals(
                Role.STAFF,
                responses.getFirst().role()
        );

        assertEquals(
                UserStatus.PENDING_ACTIVATION,
                responses.getFirst().status()
        );
    }

    @Test
    void adminShouldGetOwnShopStaffById() {

        AppUser staff =
                createUser(
                        3L,
                        "Arun Staff",
                        "arun@example.com",
                        Role.STAFF,
                        UserStatus.ACTIVE,
                        shop
                );

        when(
                permissionService.requireAdmin()
        ).thenReturn(
                adminContext
        );

        when(
                appUserRepository
                        .findAdminManageableStaffMemberById(
                                3L,
                                10L,
                                Role.STAFF
                        )
        ).thenReturn(
                Optional.of(staff)
        );

        AdminStaffMemberResponse response =
                service.getMemberById(
                        3L
                );

        assertEquals(
                3L,
                response.userId()
        );

        assertEquals(
                "Arun Staff",
                response.name()
        );

        assertEquals(
                Role.STAFF,
                response.role()
        );

        assertEquals(
                UserStatus.ACTIVE,
                response.status()
        );

        assertEquals(
                10L,
                response.shopId()
        );

        verify(
                permissionService
        ).validateAdminTargetMember(
                adminContext,
                staff
        );
    }

    @Test
    void foreignShopStaffShouldAppearAsNotFound() {

        when(
                permissionService.requireAdmin()
        ).thenReturn(
                adminContext
        );

        when(
                appUserRepository
                        .findAdminManageableStaffMemberById(
                                99L,
                                10L,
                                Role.STAFF
                        )
        ).thenReturn(
                Optional.empty()
        );

        TeamInvitationException exception =
                assertThrows(
                        TeamInvitationException.class,
                        () ->
                                service.getMemberById(
                                        99L
                                )
                );

        assertEquals(
                "Team member not found",
                exception.getMessage()
        );

        verify(
                permissionService,
                never()
        ).validateAdminTargetMember(
                org.mockito.ArgumentMatchers.any(),
                org.mockito.ArgumentMatchers.any()
        );
    }

    @Test
    void adminAccountShouldAppearAsNotFound() {

        when(
                permissionService.requireAdmin()
        ).thenReturn(
                adminContext
        );

        when(
                appUserRepository
                        .findAdminManageableStaffMemberById(
                                8L,
                                10L,
                                Role.STAFF
                        )
        ).thenReturn(
                Optional.empty()
        );

        TeamInvitationException exception =
                assertThrows(
                        TeamInvitationException.class,
                        () ->
                                service.getMemberById(
                                        8L
                                )
                );

        assertEquals(
                "Team member not found",
                exception.getMessage()
        );
    }

    @Test
    void ownerAccountShouldAppearAsNotFound() {

        when(
                permissionService.requireAdmin()
        ).thenReturn(
                adminContext
        );

        when(
                appUserRepository
                        .findAdminManageableStaffMemberById(
                                1L,
                                10L,
                                Role.STAFF
                        )
        ).thenReturn(
                Optional.empty()
        );

        TeamInvitationException exception =
                assertThrows(
                        TeamInvitationException.class,
                        () ->
                                service.getMemberById(
                                        1L
                                )
                );

        assertEquals(
                "Team member not found",
                exception.getMessage()
        );
    }

    @Test
    void invalidMemberIdShouldBeRejected() {

        TeamInvitationException exception =
                assertThrows(
                        TeamInvitationException.class,
                        () ->
                                service.getMemberById(
                                        0L
                                )
                );

        assertEquals(
                "Team member ID must be greater than zero",
                exception.getMessage()
        );

        verify(
                permissionService,
                never()
        ).requireAdmin();
    }

    @Test
    void missingShopRelationshipShouldBeRejected() {

        AppUser member =
                createUser(
                        5L,
                        "Broken Staff",
                        "broken@example.com",
                        Role.STAFF,
                        UserStatus.ACTIVE,
                        null
                );

        when(
                permissionService.requireAdmin()
        ).thenReturn(
                adminContext
        );

        when(
                appUserRepository
                        .findAdminManageableStaffMemberById(
                                5L,
                                10L,
                                Role.STAFF
                        )
        ).thenReturn(
                Optional.of(member)
        );

        TeamInvitationException exception =
                assertThrows(
                        TeamInvitationException.class,
                        () ->
                                service.getMemberById(
                                        5L
                                )
                );

        assertEquals(
                "Team member Shop relationship is invalid",
                exception.getMessage()
        );
    }

    private Shop createShop(
            Long id,
            String name
    ) {
        Shop createdShop =
                new Shop();

        createdShop.setId(id);
        createdShop.setName(name);
        createdShop.setStatus(
                ShopStatus.TRIAL
        );

        return createdShop;
    }

    private AppUser createUser(
            Long id,
            String name,
            String email,
            Role role,
            UserStatus status,
            Shop memberShop
    ) {
        AppUser user =
                new AppUser();

        user.setId(id);
        user.setName(name);
        user.setEmail(email);
        user.setRole(role);
        user.setStatus(status);
        user.setShop(memberShop);
        user.setTokenVersion(0);
        user.setFailedLoginAttempts(0);
        user.setLockedUntil(null);
        user.setPasswordChangedAt(
                LocalDateTime.now()
                        .minusDays(2)
        );
        user.setLastLoginAt(null);
        user.setCreatedAt(
                LocalDateTime.now()
                        .minusDays(3)
        );
        user.setUpdatedAt(
                LocalDateTime.now()
                        .minusDays(1)
        );

        return user;
    }
}