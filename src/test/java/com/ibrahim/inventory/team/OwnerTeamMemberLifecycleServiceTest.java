package com.ibrahim.inventory.team;

import com.ibrahim.inventory.common.enums.Role;
import com.ibrahim.inventory.common.enums.ShopStatus;
import com.ibrahim.inventory.common.enums.UserStatus;
import com.ibrahim.inventory.entity.Shop;
import com.ibrahim.inventory.exception.EmailSendException;
import com.ibrahim.inventory.exception.TeamInvitationException;
import com.ibrahim.inventory.team.dto.OwnerTeamMemberActionResponse;
import com.ibrahim.inventory.user.AppUser;
import com.ibrahim.inventory.user.AppUserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class OwnerTeamMemberLifecycleServiceTest {

    private AppUserRepository
            appUserRepository;

    private TeamInvitationPermissionService
            permissionService;

    private TeamInvitationEmailService
            emailService;

    private OwnerTeamMemberLifecycleService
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

        emailService =
                mock(
                        TeamInvitationEmailService.class
                );

        service =
                new OwnerTeamMemberLifecycleService(
                        appUserRepository,
                        permissionService,
                        emailService
                );

        shop =
                createShop();

        owner =
                createUser(
                        1L,
                        "JavaIbu",
                        "owner@example.com",
                        Role.OWNER,
                        UserStatus.ACTIVE
                );

        ownerContext =
                new TeamInvitationPermissionService
                        .ManagerContext(
                        owner,
                        shop
                );
    }

    @Test
    void ownerShouldActivatePendingAdmin() {

        AppUser member =
                createUser(
                        50L,
                        "Rahman Admin",
                        "rahman@example.com",
                        Role.ADMIN,
                        UserStatus.PENDING_ACTIVATION
                );

        member.setFailedLoginAttempts(
                3
        );

        member.setLockedUntil(
                java.time.LocalDateTime.now()
                        .plusMinutes(
                                10
                        )
        );

        arrangeOwnerMemberLookup(
                member
        );

        when(
                appUserRepository.save(
                        member
                )
        ).thenReturn(
                member
        );

        OwnerTeamMemberActionResponse response =
                service.activateMember(
                        50L
                );

        assertEquals(
                UserStatus.PENDING_ACTIVATION,
                response.previousStatus()
        );

        assertEquals(
                UserStatus.ACTIVE,
                response.currentStatus()
        );

        assertEquals(
                0,
                response.tokenVersion()
        );

        assertEquals(
                UserStatus.ACTIVE,
                member.getStatus()
        );

        assertEquals(
                0,
                member.getFailedLoginAttempts()
        );

        assertNull(
                member.getLockedUntil()
        );

        verify(
                emailService
        ).sendAccountActivatedEmail(
                "rahman@example.com",
                "Rahman Admin",
                Role.ADMIN,
                "JavaShop"
        );
    }

    @Test
    void activationEmailFailureShouldNotReverseOwnerManagedActivation() {

        AppUser member =
                createUser(
                        50L,
                        "Rahman Admin",
                        "rahman@example.com",
                        Role.ADMIN,
                        UserStatus.PENDING_ACTIVATION
                );

        member.setFailedLoginAttempts(
                3
        );

        arrangeOwnerMemberLookup(
                member
        );

        when(
                appUserRepository.save(
                        member
                )
        ).thenReturn(
                member
        );

        doThrow(
                new EmailSendException(
                        "SMTP unavailable"
                )
        ).when(
                emailService
        ).sendAccountActivatedEmail(
                "rahman@example.com",
                "Rahman Admin",
                Role.ADMIN,
                "JavaShop"
        );

        OwnerTeamMemberActionResponse response =
                service.activateMember(
                        50L
                );

        assertEquals(
                UserStatus.PENDING_ACTIVATION,
                response.previousStatus()
        );

        assertEquals(
                UserStatus.ACTIVE,
                response.currentStatus()
        );

        assertEquals(
                UserStatus.ACTIVE,
                member.getStatus()
        );

        assertEquals(
                0,
                member.getFailedLoginAttempts()
        );

        verify(
                appUserRepository
        ).save(
                member
        );

        verify(
                emailService
        ).sendAccountActivatedEmail(
                "rahman@example.com",
                "Rahman Admin",
                Role.ADMIN,
                "JavaShop"
        );
    }

    @Test
    void ownerShouldActivatePendingStaff() {

        AppUser member =
                createUser(
                        51L,
                        "Arun Staff",
                        "arun@example.com",
                        Role.STAFF,
                        UserStatus.PENDING_ACTIVATION
                );

        arrangeOwnerMemberLookup(
                member
        );

        when(
                appUserRepository.save(
                        member
                )
        ).thenReturn(
                member
        );

        OwnerTeamMemberActionResponse response =
                service.activateMember(
                        51L
                );

        assertEquals(
                Role.STAFF,
                response.role()
        );

        assertEquals(
                UserStatus.ACTIVE,
                response.currentStatus()
        );

        verify(
                emailService
        ).sendAccountActivatedEmail(
                "arun@example.com",
                "Arun Staff",
                Role.STAFF,
                "JavaShop"
        );
    }

    @Test
    void activeMemberShouldNotBeActivatedAgain() {

        AppUser member =
                createUser(
                        50L,
                        "Rahman Admin",
                        "rahman@example.com",
                        Role.ADMIN,
                        UserStatus.ACTIVE
                );

        arrangeOwnerMemberLookup(
                member
        );

        TeamInvitationException exception =
                assertThrows(
                        TeamInvitationException.class,
                        () ->
                                service.activateMember(
                                        50L
                                )
                );

        assertEquals(
                "Only a PENDING_ACTIVATION team member can be activated",
                exception.getMessage()
        );

        verify(
                appUserRepository,
                never()
        ).save(
                member
        );

        verify(
                emailService,
                never()
        ).sendAccountActivatedEmail(
                "rahman@example.com",
                "Rahman Admin",
                Role.ADMIN,
                "JavaShop"
        );
    }

    @Test
    void ownerShouldDeactivateActiveMemberAndRevokeSessions() {

        AppUser member =
                createUser(
                        50L,
                        "Rahman Admin",
                        "rahman@example.com",
                        Role.ADMIN,
                        UserStatus.ACTIVE
                );

        member.setTokenVersion(
                4
        );

        member.setFailedLoginAttempts(
                2
        );

        arrangeOwnerMemberLookup(
                member
        );

        when(
                appUserRepository.save(
                        member
                )
        ).thenReturn(
                member
        );

        OwnerTeamMemberActionResponse response =
                service.deactivateMember(
                        50L
                );

        assertEquals(
                UserStatus.ACTIVE,
                response.previousStatus()
        );

        assertEquals(
                UserStatus.INACTIVE,
                response.currentStatus()
        );

        assertEquals(
                5,
                response.tokenVersion()
        );

        assertEquals(
                5,
                member.getTokenVersion()
        );

        assertEquals(
                0,
                member.getFailedLoginAttempts()
        );

        assertNull(
                member.getLockedUntil()
        );

        verify(
                emailService
        ).sendAccountDeactivatedEmail(
                "rahman@example.com",
                "Rahman Admin",
                Role.ADMIN,
                "JavaShop"
        );
    }

    @Test
    void deactivationEmailFailureShouldNotRestoreOwnerManagedAccess() {

        AppUser member =
                createUser(
                        50L,
                        "Rahman Admin",
                        "rahman@example.com",
                        Role.ADMIN,
                        UserStatus.ACTIVE
                );

        member.setTokenVersion(
                4
        );

        member.setFailedLoginAttempts(
                2
        );

        arrangeOwnerMemberLookup(
                member
        );

        when(
                appUserRepository.save(
                        member
                )
        ).thenReturn(
                member
        );

        doThrow(
                new EmailSendException(
                        "SMTP unavailable"
                )
        ).when(
                emailService
        ).sendAccountDeactivatedEmail(
                "rahman@example.com",
                "Rahman Admin",
                Role.ADMIN,
                "JavaShop"
        );

        OwnerTeamMemberActionResponse response =
                service.deactivateMember(
                        50L
                );

        assertEquals(
                UserStatus.ACTIVE,
                response.previousStatus()
        );

        assertEquals(
                UserStatus.INACTIVE,
                response.currentStatus()
        );

        assertEquals(
                UserStatus.INACTIVE,
                member.getStatus()
        );

        assertEquals(
                5,
                member.getTokenVersion()
        );

        assertEquals(
                0,
                member.getFailedLoginAttempts()
        );

        assertNull(
                member.getLockedUntil()
        );

        verify(
                appUserRepository
        ).save(
                member
        );

        verify(
                emailService
        ).sendAccountDeactivatedEmail(
                "rahman@example.com",
                "Rahman Admin",
                Role.ADMIN,
                "JavaShop"
        );
    }

    @Test
    void ownerShouldDeactivateLockedMember() {

        AppUser member =
                createUser(
                        51L,
                        "Locked Staff",
                        "locked@example.com",
                        Role.STAFF,
                        UserStatus.LOCKED
                );

        member.setTokenVersion(
                2
        );

        member.setFailedLoginAttempts(
                5
        );

        member.setLockedUntil(
                java.time.LocalDateTime.now()
                        .plusMinutes(
                                20
                        )
        );

        arrangeOwnerMemberLookup(
                member
        );

        when(
                appUserRepository.save(
                        member
                )
        ).thenReturn(
                member
        );

        OwnerTeamMemberActionResponse response =
                service.deactivateMember(
                        51L
                );

        assertEquals(
                UserStatus.LOCKED,
                response.previousStatus()
        );

        assertEquals(
                UserStatus.INACTIVE,
                response.currentStatus()
        );

        assertEquals(
                3,
                response.tokenVersion()
        );

        assertEquals(
                0,
                member.getFailedLoginAttempts()
        );

        assertNull(
                member.getLockedUntil()
        );
    }

    @Test
    void pendingMemberShouldNotBeDeactivated() {

        AppUser member =
                createUser(
                        50L,
                        "Pending Admin",
                        "pending@example.com",
                        Role.ADMIN,
                        UserStatus.PENDING_ACTIVATION
                );

        arrangeOwnerMemberLookup(
                member
        );

        TeamInvitationException exception =
                assertThrows(
                        TeamInvitationException.class,
                        () ->
                                service.deactivateMember(
                                        50L
                                )
                );

        assertEquals(
                "Only an ACTIVE or LOCKED team member can be deactivated",
                exception.getMessage()
        );

        verify(
                appUserRepository,
                never()
        ).save(
                member
        );
    }

    @Test
    void ownerShouldReactivateInactiveMember() {

        AppUser member =
                createUser(
                        50L,
                        "Rahman Admin",
                        "rahman@example.com",
                        Role.ADMIN,
                        UserStatus.INACTIVE
                );

        member.setTokenVersion(
                5
        );

        member.setFailedLoginAttempts(
                4
        );

        member.setLockedUntil(
                java.time.LocalDateTime.now()
                        .plusMinutes(
                                10
                        )
        );

        arrangeOwnerMemberLookup(
                member
        );

        when(
                appUserRepository.save(
                        member
                )
        ).thenReturn(
                member
        );

        OwnerTeamMemberActionResponse response =
                service.reactivateMember(
                        50L
                );

        assertEquals(
                UserStatus.INACTIVE,
                response.previousStatus()
        );

        assertEquals(
                UserStatus.ACTIVE,
                response.currentStatus()
        );

        assertEquals(
                6,
                response.tokenVersion()
        );

        assertEquals(
                0,
                member.getFailedLoginAttempts()
        );

        assertNull(
                member.getLockedUntil()
        );

        verify(
                emailService
        ).sendAccountReactivatedEmail(
                "rahman@example.com",
                "Rahman Admin",
                Role.ADMIN,
                "JavaShop"
        );
    }

    @Test
    void reactivationEmailFailureShouldNotReturnOwnerManagedMemberToInactive() {

        AppUser member =
                createUser(
                        50L,
                        "Rahman Admin",
                        "rahman@example.com",
                        Role.ADMIN,
                        UserStatus.INACTIVE
                );

        member.setTokenVersion(
                5
        );

        member.setFailedLoginAttempts(
                4
        );

        arrangeOwnerMemberLookup(
                member
        );

        when(
                appUserRepository.save(
                        member
                )
        ).thenReturn(
                member
        );

        doThrow(
                new EmailSendException(
                        "SMTP unavailable"
                )
        ).when(
                emailService
        ).sendAccountReactivatedEmail(
                "rahman@example.com",
                "Rahman Admin",
                Role.ADMIN,
                "JavaShop"
        );

        OwnerTeamMemberActionResponse response =
                service.reactivateMember(
                        50L
                );

        assertEquals(
                UserStatus.INACTIVE,
                response.previousStatus()
        );

        assertEquals(
                UserStatus.ACTIVE,
                response.currentStatus()
        );

        assertEquals(
                UserStatus.ACTIVE,
                member.getStatus()
        );

        assertEquals(
                6,
                member.getTokenVersion()
        );

        assertEquals(
                0,
                member.getFailedLoginAttempts()
        );

        verify(
                appUserRepository
        ).save(
                member
        );

        verify(
                emailService
        ).sendAccountReactivatedEmail(
                "rahman@example.com",
                "Rahman Admin",
                Role.ADMIN,
                "JavaShop"
        );
    }

    @Test
    void activeMemberShouldNotBeReactivated() {

        AppUser member =
                createUser(
                        50L,
                        "Rahman Admin",
                        "rahman@example.com",
                        Role.ADMIN,
                        UserStatus.ACTIVE
                );

        arrangeOwnerMemberLookup(
                member
        );

        TeamInvitationException exception =
                assertThrows(
                        TeamInvitationException.class,
                        () ->
                                service.reactivateMember(
                                        50L
                                )
                );

        assertEquals(
                "Only an INACTIVE team member can be reactivated",
                exception.getMessage()
        );

        verify(
                appUserRepository,
                never()
        ).save(
                member
        );
    }

    @Test
    void nullTokenVersionShouldBeSafelyIncremented() {

        AppUser member =
                createUser(
                        50L,
                        "Legacy Admin",
                        "legacy@example.com",
                        Role.ADMIN,
                        UserStatus.ACTIVE
                );

        member.setTokenVersion(
                null
        );

        arrangeOwnerMemberLookup(
                member
        );

        when(
                appUserRepository.save(
                        member
                )
        ).thenReturn(
                member
        );

        OwnerTeamMemberActionResponse response =
                service.deactivateMember(
                        50L
                );

        assertEquals(
                1,
                response.tokenVersion()
        );
    }

    @Test
    void invalidMemberIdShouldBeRejectedBeforeAuthenticationLookup() {

        TeamInvitationException exception =
                assertThrows(
                        TeamInvitationException.class,
                        () ->
                                service.activateMember(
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
    void serviceShouldUseOwnerShopScopedPermissionFlow() {

        AppUser member =
                createUser(
                        50L,
                        "Rahman Admin",
                        "rahman@example.com",
                        Role.ADMIN,
                        UserStatus.PENDING_ACTIVATION
                );

        arrangeOwnerMemberLookup(
                member
        );

        when(
                appUserRepository.save(
                        member
                )
        ).thenReturn(
                member
        );

        service.activateMember(
                50L
        );

        verify(
                permissionService
        ).requireOwner();

        verify(
                permissionService
        ).findTargetUserInManagerShop(
                ownerContext,
                50L
        );

        verify(
                permissionService
        ).validateOwnerTargetMember(
                ownerContext,
                member
        );
    }

    private void arrangeOwnerMemberLookup(
            AppUser member
    ) {
        when(
                permissionService.requireOwner()
        ).thenReturn(
                ownerContext
        );

        when(
                permissionService
                        .findTargetUserInManagerShop(
                                ownerContext,
                                member.getId()
                        )
        ).thenReturn(
                member
        );
    }

    private Shop createShop() {

        Shop createdShop =
                new Shop();

        createdShop.setId(
                4L
        );

        createdShop.setName(
                "JavaShop"
        );

        createdShop.setStatus(
                ShopStatus.ACTIVE
        );

        return createdShop;
    }

    private AppUser createUser(
            Long id,
            String name,
            String email,
            Role role,
            UserStatus status
    ) {
        AppUser user =
                new AppUser();

        user.setId(
                id
        );

        user.setName(
                name
        );

        user.setEmail(
                email
        );

        user.setPassword(
                "$2a$encoded-password"
        );

        user.setRole(
                role
        );

        user.setStatus(
                status
        );

        user.setShop(
                shop
        );

        user.setTokenVersion(
                0
        );

        user.setFailedLoginAttempts(
                0
        );

        user.setLockedUntil(
                null
        );

        return user;
    }
}