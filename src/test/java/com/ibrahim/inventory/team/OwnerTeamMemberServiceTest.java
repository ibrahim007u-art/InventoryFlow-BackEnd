package com.ibrahim.inventory.team;

import com.ibrahim.inventory.common.enums.Role;
import com.ibrahim.inventory.common.enums.ShopStatus;
import com.ibrahim.inventory.common.enums.UserStatus;
import com.ibrahim.inventory.entity.Shop;
import com.ibrahim.inventory.exception.TeamInvitationException;
import com.ibrahim.inventory.team.dto.OwnerTeamMemberResponse;
import com.ibrahim.inventory.user.AppUser;
import com.ibrahim.inventory.user.AppUserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class OwnerTeamMemberServiceTest {

    private AppUserRepository
            appUserRepository;

    private TeamInvitationPermissionService
            permissionService;

    private OwnerTeamMemberService
            service;

    private Shop shop;

    private AppUser owner;

    private TeamInvitationPermissionService.ManagerContext
            ownerContext;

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
                new OwnerTeamMemberService(
                        appUserRepository,
                        permissionService
                );

        shop =
                createShop(
                        10L,
                        "JavaShop"
                );

        owner =
                createUser(
                        1L,
                        "JavaIbu",
                        "owner@example.com",
                        Role.OWNER,
                        UserStatus.ACTIVE,
                        shop
                );

        ownerContext =
                new TeamInvitationPermissionService
                        .ManagerContext(
                        owner,
                        shop
                );
    }

    @Test
    void ownerShouldListAdminAndStaffFromOwnShop() {

        AppUser admin =
                createUser(
                        2L,
                        "Rahman Admin",
                        "admin@example.com",
                        Role.ADMIN,
                        UserStatus.ACTIVE,
                        shop
                );

        AppUser staff =
                createUser(
                        3L,
                        "Arun Staff",
                        "staff@example.com",
                        Role.STAFF,
                        UserStatus.PENDING_ACTIVATION,
                        shop
                );

        when(
                permissionService.requireOwner()
        ).thenReturn(
                ownerContext
        );

        when(
                appUserRepository
                        .findOwnerManageableMembers(
                                10L,
                                List.of(
                                        Role.ADMIN,
                                        Role.STAFF
                                ),
                                null,
                                null
                        )
        ).thenReturn(
                List.of(
                        admin,
                        staff
                )
        );

        List<OwnerTeamMemberResponse> responses =
                service.getMembers(
                        null,
                        null
                );

        assertEquals(
                2,
                responses.size()
        );

        assertEquals(
                Role.ADMIN,
                responses.get(0).role()
        );

        assertEquals(
                Role.STAFF,
                responses.get(1).role()
        );

        assertEquals(
                10L,
                responses.get(0).shopId()
        );

        verify(
                appUserRepository
        ).findOwnerManageableMembers(
                10L,
                List.of(
                        Role.ADMIN,
                        Role.STAFF
                ),
                null,
                null
        );
    }

    @Test
    void ownerShouldFilterMembersByRoleAndStatus() {

        AppUser pendingStaff =
                createUser(
                        3L,
                        "Pending Staff",
                        "pending@example.com",
                        Role.STAFF,
                        UserStatus.PENDING_ACTIVATION,
                        shop
                );

        when(
                permissionService.requireOwner()
        ).thenReturn(
                ownerContext
        );

        when(
                appUserRepository
                        .findOwnerManageableMembers(
                                10L,
                                List.of(
                                        Role.ADMIN,
                                        Role.STAFF
                                ),
                                Role.STAFF,
                                UserStatus.PENDING_ACTIVATION
                        )
        ).thenReturn(
                List.of(
                        pendingStaff
                )
        );

        List<OwnerTeamMemberResponse> responses =
                service.getMembers(
                        Role.STAFF,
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
    void ownerShouldGetOwnShopMemberById() {

        AppUser admin =
                createUser(
                        2L,
                        "Rahman Admin",
                        "admin@example.com",
                        Role.ADMIN,
                        UserStatus.ACTIVE,
                        shop
                );

        when(
                permissionService.requireOwner()
        ).thenReturn(
                ownerContext
        );

        when(
                appUserRepository
                        .findOwnerManageableMemberById(
                                2L,
                                10L,
                                List.of(
                                        Role.ADMIN,
                                        Role.STAFF
                                )
                        )
        ).thenReturn(
                Optional.of(admin)
        );

        OwnerTeamMemberResponse response =
                service.getMemberById(
                        2L
                );

        assertEquals(
                2L,
                response.userId()
        );

        assertEquals(
                "Rahman Admin",
                response.name()
        );

        assertEquals(
                Role.ADMIN,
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
        ).validateOwnerTargetMember(
                ownerContext,
                admin
        );
    }

    @Test
    void foreignShopMemberShouldAppearAsNotFound() {

        when(
                permissionService.requireOwner()
        ).thenReturn(
                ownerContext
        );

        when(
                appUserRepository
                        .findOwnerManageableMemberById(
                                99L,
                                10L,
                                List.of(
                                        Role.ADMIN,
                                        Role.STAFF
                                )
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
        ).validateOwnerTargetMember(
                org.mockito.ArgumentMatchers.any(),
                org.mockito.ArgumentMatchers.any()
        );
    }

    @Test
    void ownerRoleFilterShouldBeRejected() {

        TeamInvitationException exception =
                assertThrows(
                        TeamInvitationException.class,
                        () ->
                                service.getMembers(
                                        Role.OWNER,
                                        null
                                )
                );

        assertEquals(
                "OWNER can filter only ADMIN or STAFF members",
                exception.getMessage()
        );

        verify(
                appUserRepository,
                never()
        ).findOwnerManageableMembers(
                org.mockito.ArgumentMatchers.anyLong(),
                org.mockito.ArgumentMatchers.anyList(),
                org.mockito.ArgumentMatchers.any(),
                org.mockito.ArgumentMatchers.any()
        );
    }

    @Test
    void platformAdminRoleFilterShouldBeRejected() {

        TeamInvitationException exception =
                assertThrows(
                        TeamInvitationException.class,
                        () ->
                                service.getMembers(
                                        Role.PLATFORM_ADMIN,
                                        null
                                )
                );

        assertEquals(
                "OWNER can filter only ADMIN or STAFF members",
                exception.getMessage()
        );

        verify(
                appUserRepository,
                never()
        ).findOwnerManageableMembers(
                org.mockito.ArgumentMatchers.anyLong(),
                org.mockito.ArgumentMatchers.anyList(),
                org.mockito.ArgumentMatchers.any(),
                org.mockito.ArgumentMatchers.any()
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
        ).requireOwner();
    }

    @Test
    void missingShopRelationshipShouldBeRejected() {

        AppUser member =
                createUser(
                        5L,
                        "Broken Member",
                        "broken@example.com",
                        Role.STAFF,
                        UserStatus.ACTIVE,
                        null
                );

        when(
                permissionService.requireOwner()
        ).thenReturn(
                ownerContext
        );

        when(
                appUserRepository
                        .findOwnerManageableMemberById(
                                5L,
                                10L,
                                List.of(
                                        Role.ADMIN,
                                        Role.STAFF
                                )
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