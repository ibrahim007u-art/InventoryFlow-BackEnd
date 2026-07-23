package com.ibrahim.inventory.team;

import com.ibrahim.inventory.common.enums.Role;
import com.ibrahim.inventory.common.enums.ShopStatus;
import com.ibrahim.inventory.common.enums.TeamInvitationStatus;
import com.ibrahim.inventory.common.enums.UserStatus;
import com.ibrahim.inventory.entity.Shop;
import com.ibrahim.inventory.exception.TeamInvitationException;
import com.ibrahim.inventory.team.dto.PublicTeamInvitationValidationResponse;
import com.ibrahim.inventory.user.AppUser;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class PublicTeamInvitationServiceTest {

    private TeamInvitationRepository
            repository;

    private TeamInvitationTokenService
            tokenService;

    private TeamInvitationExpiryService
            expiryService;

    private PublicTeamInvitationService
            service;

    private Shop shop;

    private AppUser owner;

    @BeforeEach
    void setUp() {
        repository =
                mock(
                        TeamInvitationRepository.class
                );

        tokenService =
                mock(
                        TeamInvitationTokenService.class
                );

        expiryService =
                mock(
                        TeamInvitationExpiryService.class
                );

        service =
                new PublicTeamInvitationService(
                        repository,
                        tokenService,
                        expiryService
                );

        shop =
                createShop(
                        10L,
                        "JavaShop"
                );

        owner =
                createManager(
                        1L,
                        "JavaIbu",
                        "owner@example.com",
                        Role.OWNER,
                        shop
                );
    }

    @Test
    void validAdminInvitationShouldReturnPublicDetails() {

        TeamInvitation invitation =
                createInvitation(
                        Role.ADMIN,
                        owner
                );

        arrangeTokenLookup(
                "raw-team-token",
                "a".repeat(64),
                invitation
        );

        when(
                expiryService
                        .isElapsedPendingInvitation(
                                invitation
                        )
        ).thenReturn(false);

        PublicTeamInvitationValidationResponse response =
                service.validateInvitation(
                        " raw-team-token "
                );

        assertEquals(
                true,
                response.valid()
        );

        assertEquals(
                100L,
                response.invitationId()
        );

        assertEquals(
                "Rahman",
                response.invitedName()
        );

        assertEquals(
                "rahman@example.com",
                response.invitedEmail()
        );

        assertEquals(
                Role.ADMIN,
                response.invitedRole()
        );

        assertEquals(
                "JavaShop",
                response.shopName()
        );

        assertEquals(
                "JavaIbu",
                response.invitedByName()
        );

        assertEquals(
                TeamInvitationStatus.PENDING,
                response.status()
        );

        assertEquals(
                "Team invitation is valid.",
                response.message()
        );

        verify(
                tokenService
        ).hashToken(
                "raw-team-token"
        );
    }

    @Test
    void validStaffInvitationFromAdminShouldPass() {

        AppUser admin =
                createManager(
                        2L,
                        "Shop Admin",
                        "admin@example.com",
                        Role.ADMIN,
                        shop
                );

        TeamInvitation invitation =
                createInvitation(
                        Role.STAFF,
                        admin
                );

        arrangeTokenLookup(
                "staff-token",
                "b".repeat(64),
                invitation
        );

        when(
                expiryService
                        .isElapsedPendingInvitation(
                                invitation
                        )
        ).thenReturn(false);

        PublicTeamInvitationValidationResponse response =
                service.validateInvitation(
                        "staff-token"
                );

        assertEquals(
                Role.STAFF,
                response.invitedRole()
        );

        assertEquals(
                "Shop Admin",
                response.invitedByName()
        );
    }

    @Test
    void blankTokenShouldBeRejected() {

        TeamInvitationException exception =
                assertThrows(
                        TeamInvitationException.class,
                        () ->
                                service.validateInvitation(
                                        "   "
                                )
                );

        assertEquals(
                "Invalid or expired team invitation",
                exception.getMessage()
        );

        verify(
                repository,
                never()
        ).findWithRelationsByTokenHash(
                anyString()
        );
    }

    @Test
    void tokenHashingFailureShouldBeConvertedToSafeError() {

        when(
                tokenService.hashToken(
                        "bad-token"
                )
        ).thenThrow(
                new IllegalArgumentException(
                        "Internal token validation message"
                )
        );

        TeamInvitationException exception =
                assertThrows(
                        TeamInvitationException.class,
                        () ->
                                service.validateInvitation(
                                        "bad-token"
                                )
                );

        assertEquals(
                "Invalid or expired team invitation",
                exception.getMessage()
        );

        verify(
                repository,
                never()
        ).findWithRelationsByTokenHash(
                anyString()
        );
    }

    @Test
    void unknownTokenShouldBeRejected() {

        when(
                tokenService.hashToken(
                        "unknown-token"
                )
        ).thenReturn(
                "c".repeat(64)
        );

        when(
                repository.findWithRelationsByTokenHash(
                        "c".repeat(64)
                )
        ).thenReturn(
                Optional.empty()
        );

        TeamInvitationException exception =
                assertThrows(
                        TeamInvitationException.class,
                        () ->
                                service.validateInvitation(
                                        "unknown-token"
                                )
                );

        assertEquals(
                "Invalid or expired team invitation",
                exception.getMessage()
        );
    }

    @Test
    void elapsedPendingInvitationShouldBeMarkedExpired() {

        TeamInvitation invitation =
                createInvitation(
                        Role.ADMIN,
                        owner
                );

        arrangeTokenLookup(
                "expired-token",
                "d".repeat(64),
                invitation
        );

        when(
                expiryService
                        .isElapsedPendingInvitation(
                                invitation
                        )
        ).thenReturn(true);

        TeamInvitationException exception =
                assertThrows(
                        TeamInvitationException.class,
                        () ->
                                service.validateInvitation(
                                        "expired-token"
                                )
                );

        assertEquals(
                "Invalid or expired team invitation",
                exception.getMessage()
        );

        verify(
                expiryService
        ).markExpired(
                100L
        );
    }

    @Test
    void acceptedInvitationShouldBeRejected() {

        assertUnavailableStatusRejected(
                TeamInvitationStatus.ACCEPTED,
                "accepted-token",
                "e".repeat(64)
        );
    }

    @Test
    void declinedInvitationShouldBeRejected() {

        assertUnavailableStatusRejected(
                TeamInvitationStatus.DECLINED,
                "declined-token",
                "3".repeat(64)
        );
    }

    @Test
    void cancelledInvitationShouldBeRejected() {

        assertUnavailableStatusRejected(
                TeamInvitationStatus.CANCELLED,
                "cancelled-token",
                "4".repeat(64)
        );
    }

    @Test
    void expiredInvitationShouldBeRejected() {

        assertUnavailableStatusRejected(
                TeamInvitationStatus.EXPIRED,
                "expired-status-token",
                "5".repeat(64)
        );
    }

    @Test
    void adminMustNotBeInvitedByAnotherAdmin() {

        AppUser admin =
                createManager(
                        2L,
                        "Shop Admin",
                        "admin@example.com",
                        Role.ADMIN,
                        shop
                );

        TeamInvitation invitation =
                createInvitation(
                        Role.ADMIN,
                        admin
                );

        arrangeValidPendingLookup(
                "invalid-manager-token",
                "f".repeat(64),
                invitation
        );

        TeamInvitationException exception =
                assertThrows(
                        TeamInvitationException.class,
                        () ->
                                service.validateInvitation(
                                        "invalid-manager-token"
                                )
                );

        assertEquals(
                "ADMIN invitations must be created by an OWNER",
                exception.getMessage()
        );
    }

    @Test
    void invalidInvitedRoleShouldBeRejected() {

        TeamInvitation invitation =
                createInvitation(
                        Role.OWNER,
                        owner
                );

        arrangeValidPendingLookup(
                "invalid-role-token",
                "6".repeat(64),
                invitation
        );

        TeamInvitationException exception =
                assertThrows(
                        TeamInvitationException.class,
                        () ->
                                service.validateInvitation(
                                        "invalid-role-token"
                                )
                );

        assertEquals(
                "Team invitation role is invalid",
                exception.getMessage()
        );
    }

    @Test
    void invalidInviterRoleShouldBeRejected() {

        AppUser staff =
                createManager(
                        3L,
                        "Existing Staff",
                        "staff@example.com",
                        Role.STAFF,
                        shop
                );

        TeamInvitation invitation =
                createInvitation(
                        Role.STAFF,
                        staff
                );

        arrangeValidPendingLookup(
                "invalid-inviter-token",
                "7".repeat(64),
                invitation
        );

        TeamInvitationException exception =
                assertThrows(
                        TeamInvitationException.class,
                        () ->
                                service.validateInvitation(
                                        "invalid-inviter-token"
                                )
                );

        assertEquals(
                "Team invitation manager is invalid",
                exception.getMessage()
        );
    }

    @Test
    void inviterAndInvitationMustBelongToSameShop() {

        Shop otherShop =
                createShop(
                        20L,
                        "Other Shop"
                );

        AppUser otherOwner =
                createManager(
                        3L,
                        "Other Owner",
                        "other-owner@example.com",
                        Role.OWNER,
                        otherShop
                );

        TeamInvitation invitation =
                createInvitation(
                        Role.ADMIN,
                        otherOwner
                );

        invitation.setShop(
                shop
        );

        arrangeValidPendingLookup(
                "cross-shop-token",
                "1".repeat(64),
                invitation
        );

        TeamInvitationException exception =
                assertThrows(
                        TeamInvitationException.class,
                        () ->
                                service.validateInvitation(
                                        "cross-shop-token"
                                )
                );

        assertEquals(
                "Team invitation Shop relationship is invalid",
                exception.getMessage()
        );
    }

    @Test
    void invitationWithCreatedUserShouldBeRejected() {

        TeamInvitation invitation =
                createInvitation(
                        Role.ADMIN,
                        owner
                );

        AppUser createdUser =
                new AppUser();

        createdUser.setId(50L);
        createdUser.setName(
                "Rahman"
        );
        createdUser.setEmail(
                "rahman@example.com"
        );
        createdUser.setRole(
                Role.ADMIN
        );
        createdUser.setStatus(
                UserStatus.PENDING_ACTIVATION
        );
        createdUser.setShop(
                shop
        );

        invitation.setCreatedUser(
                createdUser
        );

        arrangeValidPendingLookup(
                "used-token",
                "2".repeat(64),
                invitation
        );

        TeamInvitationException exception =
                assertThrows(
                        TeamInvitationException.class,
                        () ->
                                service.validateInvitation(
                                        "used-token"
                                )
                );

        assertEquals(
                "Team invitation has already created an account",
                exception.getMessage()
        );
    }

    @Test
    void missingInvitationIdentityShouldBeRejected() {

        TeamInvitation invitation =
                createInvitation(
                        Role.ADMIN,
                        owner
                );

        invitation.setInvitedEmail(
                "   "
        );

        arrangeValidPendingLookup(
                "missing-identity-token",
                "8".repeat(64),
                invitation
        );

        TeamInvitationException exception =
                assertThrows(
                        TeamInvitationException.class,
                        () ->
                                service.validateInvitation(
                                        "missing-identity-token"
                                )
                );

        assertEquals(
                "Team invitation identity data is incomplete",
                exception.getMessage()
        );
    }

    @Test
    void missingInvitationShopShouldBeRejected() {

        TeamInvitation invitation =
                createInvitation(
                        Role.ADMIN,
                        owner
                );

        invitation.setShop(null);

        arrangeValidPendingLookup(
                "missing-shop-token",
                "9".repeat(64),
                invitation
        );

        TeamInvitationException exception =
                assertThrows(
                        TeamInvitationException.class,
                        () ->
                                service.validateInvitation(
                                        "missing-shop-token"
                                )
                );

        assertEquals(
                "Team invitation data is incomplete",
                exception.getMessage()
        );
    }

    @Test
    void missingInviterShouldBeRejected() {

        TeamInvitation invitation =
                createInvitation(
                        Role.ADMIN,
                        owner
                );

        invitation.setInvitedByUser(null);

        arrangeValidPendingLookup(
                "missing-inviter-token",
                "0".repeat(64),
                invitation
        );

        TeamInvitationException exception =
                assertThrows(
                        TeamInvitationException.class,
                        () ->
                                service.validateInvitation(
                                        "missing-inviter-token"
                                )
                );

        assertEquals(
                "Team invitation data is incomplete",
                exception.getMessage()
        );
    }

    private void assertUnavailableStatusRejected(
            TeamInvitationStatus status,
            String rawToken,
            String tokenHash
    ) {
        TeamInvitation invitation =
                createInvitation(
                        Role.ADMIN,
                        owner
                );

        invitation.setStatus(
                status
        );

        arrangeTokenLookup(
                rawToken,
                tokenHash,
                invitation
        );

        TeamInvitationException exception =
                assertThrows(
                        TeamInvitationException.class,
                        () ->
                                service.validateInvitation(
                                        rawToken
                                )
                );

        assertEquals(
                "Team invitation has already been used or is no longer available",
                exception.getMessage()
        );

        verify(
                expiryService,
                never()
        ).markExpired(
                invitation.getId()
        );
    }

    private void arrangeValidPendingLookup(
            String rawToken,
            String tokenHash,
            TeamInvitation invitation
    ) {
        arrangeTokenLookup(
                rawToken,
                tokenHash,
                invitation
        );

        when(
                expiryService
                        .isElapsedPendingInvitation(
                                invitation
                        )
        ).thenReturn(false);
    }

    private void arrangeTokenLookup(
            String rawToken,
            String tokenHash,
            TeamInvitation invitation
    ) {
        when(
                tokenService.hashToken(
                        rawToken
                )
        ).thenReturn(
                tokenHash
        );

        when(
                repository.findWithRelationsByTokenHash(
                        tokenHash
                )
        ).thenReturn(
                Optional.of(invitation)
        );
    }

    private TeamInvitation createInvitation(
            Role invitedRole,
            AppUser invitedBy
    ) {
        TeamInvitation invitation =
                new TeamInvitation();

        invitation.setId(100L);
        invitation.setShop(shop);
        invitation.setInvitedName(
                "Rahman"
        );
        invitation.setInvitedEmail(
                "rahman@example.com"
        );
        invitation.setInvitedRole(
                invitedRole
        );
        invitation.setTokenHash(
                "a".repeat(64)
        );
        invitation.setStatus(
                TeamInvitationStatus.PENDING
        );
        invitation.setInvitedByUser(
                invitedBy
        );
        invitation.setMessage(
                "Welcome to JavaShop."
        );
        invitation.setExpiresAt(
                LocalDateTime.now()
                        .plusHours(72)
        );
        invitation.setCreatedUser(null);

        return invitation;
    }

    @Test
    void missingInvitationIdShouldBeRejected() {

        TeamInvitation invitation =
                createInvitation(
                        Role.ADMIN,
                        owner
                );

        invitation.setId(
                null
        );

        TeamInvitationException exception =
                assertThrows(
                        TeamInvitationException.class,
                        () ->
                                service.validateInvitationIntegrity(
                                        invitation
                                )
                );

        assertEquals(
                "Team invitation data is incomplete",
                exception.getMessage()
        );
    }


    @Test
    void invitationShopWithoutIdShouldBeRejected() {

        TeamInvitation invitation =
                createInvitation(
                        Role.ADMIN,
                        owner
                );

        invitation.getShop()
                .setId(
                        null
                );

        TeamInvitationException exception =
                assertThrows(
                        TeamInvitationException.class,
                        () ->
                                service.validateInvitationIntegrity(
                                        invitation
                                )
                );

        assertEquals(
                "Team invitation data is incomplete",
                exception.getMessage()
        );
    }

    @Test
    void missingInvitingManagerShouldBeRejected() {

        TeamInvitation invitation =
                createInvitation(
                        Role.ADMIN,
                        owner
                );

        invitation.setInvitedByUser(
                null
        );

        TeamInvitationException exception =
                assertThrows(
                        TeamInvitationException.class,
                        () ->
                                service.validateInvitationIntegrity(
                                        invitation
                                )
                );

        assertEquals(
                "Team invitation data is incomplete",
                exception.getMessage()
        );
    }

    @Test
    void invitingManagerWithoutIdShouldBeRejected() {

        TeamInvitation invitation =
                createInvitation(
                        Role.ADMIN,
                        owner
                );

        invitation.getInvitedByUser()
                .setId(
                        null
                );

        TeamInvitationException exception =
                assertThrows(
                        TeamInvitationException.class,
                        () ->
                                service.validateInvitationIntegrity(
                                        invitation
                                )
                );

        assertEquals(
                "Team invitation data is incomplete",
                exception.getMessage()
        );
    }

    @Test
    void blankInvitedNameShouldBeRejected() {

        TeamInvitation invitation =
                createInvitation(
                        Role.ADMIN,
                        owner
                );

        invitation.setInvitedName(
                "   "
        );

        TeamInvitationException exception =
                assertThrows(
                        TeamInvitationException.class,
                        () ->
                                service.validateInvitationIntegrity(
                                        invitation
                                )
                );

        assertEquals(
                "Team invitation identity data is incomplete",
                exception.getMessage()
        );
    }

    @Test
    void blankInvitedEmailShouldBeRejected() {

        TeamInvitation invitation =
                createInvitation(
                        Role.ADMIN,
                        owner
                );

        invitation.setInvitedEmail(
                "   "
        );

        TeamInvitationException exception =
                assertThrows(
                        TeamInvitationException.class,
                        () ->
                                service.validateInvitationIntegrity(
                                        invitation
                                )
                );

        assertEquals(
                "Team invitation identity data is incomplete",
                exception.getMessage()
        );
    }

    @Test
    void ownerRoleInvitationTamperingShouldBeRejected() {

        TeamInvitation invitation =
                createInvitation(
                        Role.OWNER,
                        owner
                );

        TeamInvitationException exception =
                assertThrows(
                        TeamInvitationException.class,
                        () ->
                                service.validateInvitationIntegrity(
                                        invitation
                                )
                );

        assertEquals(
                "Team invitation role is invalid",
                exception.getMessage()
        );
    }

    @Test
    void platformAdminRoleInvitationTamperingShouldBeRejected() {

        TeamInvitation invitation =
                createInvitation(
                        Role.PLATFORM_ADMIN,
                        owner
                );

        TeamInvitationException exception =
                assertThrows(
                        TeamInvitationException.class,
                        () ->
                                service.validateInvitationIntegrity(
                                        invitation
                                )
                );

        assertEquals(
                "Team invitation role is invalid",
                exception.getMessage()
        );
    }

    @Test
    void nullInvitedRoleShouldBeRejected() {

        TeamInvitation invitation =
                createInvitation(
                        null,
                        owner
                );

        TeamInvitationException exception =
                assertThrows(
                        TeamInvitationException.class,
                        () ->
                                service.validateInvitationIntegrity(
                                        invitation
                                )
                );

        assertEquals(
                "Team invitation role is invalid",
                exception.getMessage()
        );
    }

    @Test
    void staffUserMustNotActAsInvitationManager() {

        AppUser staffManager =
                createManager(
                        4L,
                        "Unauthorized Staff",
                        "staff-manager@example.com",
                        Role.STAFF,
                        shop
                );

        TeamInvitation invitation =
                createInvitation(
                        Role.STAFF,
                        staffManager
                );

        TeamInvitationException exception =
                assertThrows(
                        TeamInvitationException.class,
                        () ->
                                service.validateInvitationIntegrity(
                                        invitation
                                )
                );

        assertEquals(
                "Team invitation manager is invalid",
                exception.getMessage()
        );
    }

    @Test
    void platformAdminMustNotActAsShopInvitationManager() {

        AppUser platformAdmin =
                createManager(
                        5L,
                        "Platform Admin",
                        "platform@example.com",
                        Role.PLATFORM_ADMIN,
                        shop
                );

        TeamInvitation invitation =
                createInvitation(
                        Role.STAFF,
                        platformAdmin
                );

        TeamInvitationException exception =
                assertThrows(
                        TeamInvitationException.class,
                        () ->
                                service.validateInvitationIntegrity(
                                        invitation
                                )
                );

        assertEquals(
                "Team invitation manager is invalid",
                exception.getMessage()
        );
    }

    @Test
    void managerWithoutShopShouldBeRejected() {

        AppUser ownerWithoutShop =
                createManager(
                        6L,
                        "Owner Without Shop",
                        "owner-without-shop@example.com",
                        Role.OWNER,
                        null
                );

        TeamInvitation invitation =
                createInvitation(
                        Role.ADMIN,
                        ownerWithoutShop
                );

        TeamInvitationException exception =
                assertThrows(
                        TeamInvitationException.class,
                        () ->
                                service.validateInvitationIntegrity(
                                        invitation
                                )
                );

        assertEquals(
                "Team invitation Shop relationship is invalid",
                exception.getMessage()
        );
    }

    @Test
    void managerShopWithoutIdShouldBeRejected() {

        Shop managerShopWithoutId =
                new Shop();

        managerShopWithoutId.setId(
                null
        );

        managerShopWithoutId.setName(
                "Tampered Shop"
        );

        managerShopWithoutId.setStatus(
                ShopStatus.TRIAL
        );

        AppUser tamperedOwner =
                createManager(
                        7L,
                        "Tampered Owner",
                        "tampered-owner@example.com",
                        Role.OWNER,
                        managerShopWithoutId
                );

        TeamInvitation invitation =
                createInvitation(
                        Role.ADMIN,
                        tamperedOwner
                );

        TeamInvitationException exception =
                assertThrows(
                        TeamInvitationException.class,
                        () ->
                                service.validateInvitationIntegrity(
                                        invitation
                                )
                );

        assertEquals(
                "Team invitation Shop relationship is invalid",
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

    private AppUser createManager(
            Long id,
            String name,
            String email,
            Role role,
            Shop managerShop
    ) {
        AppUser manager =
                new AppUser();

        manager.setId(id);
        manager.setName(name);
        manager.setEmail(email);
        manager.setRole(role);
        manager.setStatus(
                UserStatus.ACTIVE
        );
        manager.setShop(
                managerShop
        );
        manager.setTokenVersion(0);
        manager.setFailedLoginAttempts(0);

        return manager;
    }
}