package com.ibrahim.inventory.team;

import com.ibrahim.inventory.common.enums.Role;
import com.ibrahim.inventory.common.enums.ShopStatus;
import com.ibrahim.inventory.common.enums.UserStatus;
import com.ibrahim.inventory.entity.Shop;
import com.ibrahim.inventory.exception.EmailSendException;
import com.ibrahim.inventory.exception.TeamInvitationException;
import com.ibrahim.inventory.team.dto.AdminStaffMemberActionResponse;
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

class AdminStaffMemberLifecycleServiceTest {

    private AppUserRepository
            appUserRepository;

    private TeamInvitationPermissionService
            permissionService;

    private TeamInvitationEmailService
            emailService;

    private AdminStaffMemberLifecycleService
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

        emailService =
                mock(
                        TeamInvitationEmailService.class
                );

        service =
                new AdminStaffMemberLifecycleService(
                        appUserRepository,
                        permissionService,
                        emailService
                );

        shop =
                createShop();

        admin =
                createUser(
                        2L,
                        "Rahman Admin",
                        "admin@example.com",
                        Role.ADMIN,
                        UserStatus.ACTIVE
                );

        adminContext =
                new TeamInvitationPermissionService
                        .ManagerContext(
                        admin,
                        shop
                );
    }

    @Test
    void adminShouldActivatePendingStaff() {

        AppUser member =
                createUser(
                        50L,
                        "Arun Staff",
                        "arun@example.com",
                        Role.STAFF,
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

        arrangeAdminMemberLookup(
                member
        );

        when(
                appUserRepository.save(
                        member
                )
        ).thenReturn(
                member
        );

        AdminStaffMemberActionResponse response =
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
                Role.STAFF,
                response.role()
        );

        assertEquals(
                0,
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
        ).sendAccountActivatedEmail(
                "arun@example.com",
                "Arun Staff",
                Role.STAFF,
                "JavaShop"
        );
    }

    @Test
    void activationEmailFailureShouldNotReverseAdminManagedStaffActivation() {

        AppUser member =
                createUser(
                        50L,
                        "Arun Staff",
                        "arun@example.com",
                        Role.STAFF,
                        UserStatus.PENDING_ACTIVATION
                );

        member.setFailedLoginAttempts(
                3
        );

        arrangeAdminMemberLookup(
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
                "arun@example.com",
                "Arun Staff",
                Role.STAFF,
                "JavaShop"
        );

        AdminStaffMemberActionResponse response =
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
                "arun@example.com",
                "Arun Staff",
                Role.STAFF,
                "JavaShop"
        );
    }

    @Test
    void activeStaffShouldNotBeActivatedAgain() {

        AppUser member =
                createUser(
                        50L,
                        "Arun Staff",
                        "arun@example.com",
                        Role.STAFF,
                        UserStatus.ACTIVE
                );

        arrangeAdminMemberLookup(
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
                "Only a PENDING_ACTIVATION STAFF member can be activated",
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
                "arun@example.com",
                "Arun Staff",
                Role.STAFF,
                "JavaShop"
        );
    }

    @Test
    void adminShouldDeactivateActiveStaffAndRevokeSessions() {

        AppUser member =
                createUser(
                        50L,
                        "Arun Staff",
                        "arun@example.com",
                        Role.STAFF,
                        UserStatus.ACTIVE
                );

        member.setTokenVersion(
                4
        );

        member.setFailedLoginAttempts(
                2
        );

        arrangeAdminMemberLookup(
                member
        );

        when(
                appUserRepository.save(
                        member
                )
        ).thenReturn(
                member
        );

        AdminStaffMemberActionResponse response =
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
                "arun@example.com",
                "Arun Staff",
                Role.STAFF,
                "JavaShop"
        );
    }

    @Test
    void deactivationEmailFailureShouldNotRestoreAdminManagedStaffAccess() {

        AppUser member =
                createUser(
                        50L,
                        "Arun Staff",
                        "arun@example.com",
                        Role.STAFF,
                        UserStatus.ACTIVE
                );

        member.setTokenVersion(
                4
        );

        member.setFailedLoginAttempts(
                2
        );

        arrangeAdminMemberLookup(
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
                "arun@example.com",
                "Arun Staff",
                Role.STAFF,
                "JavaShop"
        );

        AdminStaffMemberActionResponse response =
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
                "arun@example.com",
                "Arun Staff",
                Role.STAFF,
                "JavaShop"
        );
    }

    @Test
    void adminShouldDeactivateLockedStaff() {

        AppUser member =
                createUser(
                        50L,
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

        arrangeAdminMemberLookup(
                member
        );

        when(
                appUserRepository.save(
                        member
                )
        ).thenReturn(
                member
        );

        AdminStaffMemberActionResponse response =
                service.deactivateMember(
                        50L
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
    void pendingStaffShouldNotBeDeactivated() {

        AppUser member =
                createUser(
                        50L,
                        "Pending Staff",
                        "pending@example.com",
                        Role.STAFF,
                        UserStatus.PENDING_ACTIVATION
                );

        arrangeAdminMemberLookup(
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
                "Only an ACTIVE or LOCKED STAFF member can be deactivated",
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
    void adminShouldReactivateInactiveStaff() {

        AppUser member =
                createUser(
                        50L,
                        "Arun Staff",
                        "arun@example.com",
                        Role.STAFF,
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

        arrangeAdminMemberLookup(
                member
        );

        when(
                appUserRepository.save(
                        member
                )
        ).thenReturn(
                member
        );

        AdminStaffMemberActionResponse response =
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
                "arun@example.com",
                "Arun Staff",
                Role.STAFF,
                "JavaShop"
        );
    }

    @Test
    void reactivationEmailFailureShouldNotReturnAdminManagedStaffToInactive() {

        AppUser member =
                createUser(
                        50L,
                        "Arun Staff",
                        "arun@example.com",
                        Role.STAFF,
                        UserStatus.INACTIVE
                );

        member.setTokenVersion(
                5
        );

        member.setFailedLoginAttempts(
                4
        );

        arrangeAdminMemberLookup(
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
                "arun@example.com",
                "Arun Staff",
                Role.STAFF,
                "JavaShop"
        );

        AdminStaffMemberActionResponse response =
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
                "arun@example.com",
                "Arun Staff",
                Role.STAFF,
                "JavaShop"
        );
    }

    @Test
    void activeStaffShouldNotBeReactivated() {

        AppUser member =
                createUser(
                        50L,
                        "Arun Staff",
                        "arun@example.com",
                        Role.STAFF,
                        UserStatus.ACTIVE
                );

        arrangeAdminMemberLookup(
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
                "Only an INACTIVE STAFF member can be reactivated",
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
                        "Legacy Staff",
                        "legacy@example.com",
                        Role.STAFF,
                        UserStatus.ACTIVE
                );

        member.setTokenVersion(
                null
        );

        arrangeAdminMemberLookup(
                member
        );

        when(
                appUserRepository.save(
                        member
                )
        ).thenReturn(
                member
        );

        AdminStaffMemberActionResponse response =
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
        ).requireAdmin();
    }

    @Test
    void serviceShouldUseAdminShopScopedPermissionFlow() {

        AppUser member =
                createUser(
                        50L,
                        "Arun Staff",
                        "arun@example.com",
                        Role.STAFF,
                        UserStatus.PENDING_ACTIVATION
                );

        arrangeAdminMemberLookup(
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
        ).requireAdmin();

        verify(
                permissionService
        ).findTargetUserInManagerShop(
                adminContext,
                50L
        );

        verify(
                permissionService
        ).validateAdminTargetMember(
                adminContext,
                member
        );
    }

    @Test
    void adminRoleTargetShouldBeRejected() {

        AppUser member =
                createUser(
                        60L,
                        "Other Admin",
                        "other-admin@example.com",
                        Role.ADMIN,
                        UserStatus.PENDING_ACTIVATION
                );

        arrangeAdminMemberLookup(
                member
        );

        doThrow(
                TeamInvitationException.forbidden(
                        "ADMIN may manage only STAFF users"
                )
        ).when(
                permissionService
        ).validateAdminTargetMember(
                adminContext,
                member
        );

        TeamInvitationException exception =
                assertThrows(
                        TeamInvitationException.class,
                        () ->
                                service.activateMember(
                                        60L
                                )
                );

        assertEquals(
                "ADMIN may manage only STAFF users",
                exception.getMessage()
        );

        verify(
                appUserRepository,
                never()
        ).save(
                member
        );
    }

    private void arrangeAdminMemberLookup(
            AppUser member
    ) {
        when(
                permissionService.requireAdmin()
        ).thenReturn(
                adminContext
        );

        when(
                permissionService
                        .findTargetUserInManagerShop(
                                adminContext,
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