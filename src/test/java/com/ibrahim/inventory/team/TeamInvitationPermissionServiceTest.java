package com.ibrahim.inventory.team;

import com.ibrahim.inventory.common.enums.Role;
import com.ibrahim.inventory.common.enums.ShopStatus;
import com.ibrahim.inventory.common.enums.UserStatus;
import com.ibrahim.inventory.entity.Shop;
import com.ibrahim.inventory.exception.TeamInvitationException;
import com.ibrahim.inventory.security.service.AuthenticationPolicyService;
import com.ibrahim.inventory.user.AppUser;
import com.ibrahim.inventory.user.AppUserRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class TeamInvitationPermissionServiceTest {

    private AppUserRepository appUserRepository;

    private AuthenticationPolicyService
            authenticationPolicyService;

    private TeamInvitationPermissionService
            permissionService;

    @BeforeEach
    void setUp() {

        appUserRepository =
                mock(
                        AppUserRepository.class
                );

        authenticationPolicyService =
                mock(
                        AuthenticationPolicyService.class
                );

        permissionService =
                new TeamInvitationPermissionService(
                        appUserRepository,
                        authenticationPolicyService
                );
    }

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void ownerShouldReceiveAuthoritativeShopContext() {

        Shop shop =
                createShop(
                        10L,
                        "JavaShop"
                );

        AppUser owner =
                createUser(
                        1L,
                        "JavaIbu",
                        "owner@example.com",
                        Role.OWNER,
                        shop
                );

        authenticate(
                owner.getEmail()
        );

        when(
                appUserRepository
                        .findWithShopByEmail(
                                owner.getEmail()
                        )
        ).thenReturn(
                Optional.of(owner)
        );

        TeamInvitationPermissionService.ManagerContext
                context =
                permissionService.requireOwner();

        assertNotNull(context);

        assertEquals(
                owner,
                context.manager()
        );

        assertEquals(
                shop,
                context.shop()
        );

        verify(authenticationPolicyService)
                .validateUserAndShop(owner);
    }

    @Test
    void adminShouldNotReceiveOwnerPermission() {

        Shop shop =
                createShop(
                        10L,
                        "JavaShop"
                );

        AppUser admin =
                createUser(
                        2L,
                        "Rahman",
                        "admin@example.com",
                        Role.ADMIN,
                        shop
                );

        authenticate(
                admin.getEmail()
        );

        when(
                appUserRepository
                        .findWithShopByEmail(
                                admin.getEmail()
                        )
        ).thenReturn(
                Optional.of(admin)
        );

        TeamInvitationException exception =
                assertThrows(
                        TeamInvitationException.class,
                        () ->
                                permissionService
                                        .requireOwner()
                );

        assertEquals(
                "Only an OWNER can perform this operation",
                exception.getMessage()
        );
    }

    @Test
    void ownerShouldInviteAdminOrStaffOnly() {

        permissionService
                .validateOwnerInvitedRole(
                        Role.ADMIN
                );

        permissionService
                .validateOwnerInvitedRole(
                        Role.STAFF
                );

        assertThrows(
                TeamInvitationException.class,
                () ->
                        permissionService
                                .validateOwnerInvitedRole(
                                        Role.OWNER
                                )
        );

        assertThrows(
                TeamInvitationException.class,
                () ->
                        permissionService
                                .validateOwnerInvitedRole(
                                        Role.PLATFORM_ADMIN
                                )
        );
    }

    @Test
    void adminInvitedRoleShouldAlwaysBeStaff() {

        Role invitedRole =
                permissionService
                        .getAdminInvitedRole();

        assertEquals(
                Role.STAFF,
                invitedRole
        );
    }

    @Test
    void ownerShouldManageAdminAndStaffInSameShop() {

        Shop shop =
                createShop(
                        10L,
                        "JavaShop"
                );

        AppUser owner =
                createUser(
                        1L,
                        "JavaIbu",
                        "owner@example.com",
                        Role.OWNER,
                        shop
                );

        AppUser admin =
                createUser(
                        2L,
                        "Rahman",
                        "admin@example.com",
                        Role.ADMIN,
                        shop
                );

        AppUser staff =
                createUser(
                        3L,
                        "Arjun",
                        "staff@example.com",
                        Role.STAFF,
                        shop
                );

        TeamInvitationPermissionService.ManagerContext
                context =
                new TeamInvitationPermissionService
                        .ManagerContext(
                        owner,
                        shop
                );

        permissionService
                .validateOwnerTargetMember(
                        context,
                        admin
                );

        permissionService
                .validateOwnerTargetMember(
                        context,
                        staff
                );
    }

    @Test
    void adminShouldManageStaffOnly() {

        Shop shop =
                createShop(
                        10L,
                        "JavaShop"
                );

        AppUser adminManager =
                createUser(
                        2L,
                        "Rahman",
                        "admin@example.com",
                        Role.ADMIN,
                        shop
                );

        AppUser staff =
                createUser(
                        3L,
                        "Arjun",
                        "staff@example.com",
                        Role.STAFF,
                        shop
                );

        AppUser anotherAdmin =
                createUser(
                        4L,
                        "Kumar",
                        "admin2@example.com",
                        Role.ADMIN,
                        shop
                );

        TeamInvitationPermissionService.ManagerContext
                context =
                new TeamInvitationPermissionService
                        .ManagerContext(
                        adminManager,
                        shop
                );

        permissionService
                .validateAdminTargetMember(
                        context,
                        staff
                );

        assertThrows(
                TeamInvitationException.class,
                () ->
                        permissionService
                                .validateAdminTargetMember(
                                        context,
                                        anotherAdmin
                                )
        );
    }

    @Test
    void crossShopMemberManagementShouldBeBlocked() {

        Shop javaShop =
                createShop(
                        10L,
                        "JavaShop"
                );

        Shop mobileShop =
                createShop(
                        20L,
                        "MobileShop"
                );

        AppUser owner =
                createUser(
                        1L,
                        "JavaIbu",
                        "owner@example.com",
                        Role.OWNER,
                        javaShop
                );

        AppUser otherShopStaff =
                createUser(
                        5L,
                        "Outside Staff",
                        "outside@example.com",
                        Role.STAFF,
                        mobileShop
                );

        TeamInvitationPermissionService.ManagerContext
                context =
                new TeamInvitationPermissionService
                        .ManagerContext(
                        owner,
                        javaShop
                );

        assertThrows(
                TeamInvitationException.class,
                () ->
                        permissionService
                                .validateOwnerTargetMember(
                                        context,
                                        otherShopStaff
                                )
        );
    }

    @Test
    void managerShouldNotManageOwnAccount() {

        Shop shop =
                createShop(
                        10L,
                        "JavaShop"
                );

        AppUser owner =
                createUser(
                        1L,
                        "JavaIbu",
                        "owner@example.com",
                        Role.OWNER,
                        shop
                );

        TeamInvitationPermissionService.ManagerContext
                context =
                new TeamInvitationPermissionService
                        .ManagerContext(
                        owner,
                        shop
                );

        assertThrows(
                TeamInvitationException.class,
                () ->
                        permissionService
                                .validateOwnerTargetMember(
                                        context,
                                        owner
                                )
        );
    }

    @Test
    void adminShouldNotManageAdminInvitation() {

        Shop shop =
                createShop(
                        10L,
                        "JavaShop"
                );

        AppUser adminManager =
                createUser(
                        2L,
                        "Rahman",
                        "admin@example.com",
                        Role.ADMIN,
                        shop
                );

        TeamInvitation invitation =
                new TeamInvitation();

        invitation.setId(50L);
        invitation.setShop(shop);
        invitation.setInvitedRole(
                Role.ADMIN
        );

        TeamInvitationPermissionService.ManagerContext
                context =
                new TeamInvitationPermissionService
                        .ManagerContext(
                        adminManager,
                        shop
                );

        assertThrows(
                TeamInvitationException.class,
                () ->
                        permissionService
                                .validateAdminInvitation(
                                        context,
                                        invitation
                                )
        );
    }

    private void authenticate(
            String email
    ) {
        UsernamePasswordAuthenticationToken
                authentication =
                UsernamePasswordAuthenticationToken
                        .authenticated(
                                email,
                                null,
                                java.util.List.of()
                        );

        SecurityContextHolder
                .getContext()
                .setAuthentication(
                        authentication
                );
    }

    private Shop createShop(
            Long id,
            String name
    ) {
        Shop shop =
                new Shop();

        shop.setId(id);
        shop.setName(name);
        shop.setStatus(
                ShopStatus.TRIAL
        );

        return shop;
    }

    private AppUser createUser(
            Long id,
            String name,
            String email,
            Role role,
            Shop shop
    ) {
        AppUser user =
                new AppUser();

        user.setId(id);
        user.setName(name);
        user.setEmail(email);
        user.setRole(role);
        user.setStatus(
                UserStatus.ACTIVE
        );
        user.setShop(shop);
        user.setTokenVersion(0);
        user.setFailedLoginAttempts(0);

        return user;
    }
}