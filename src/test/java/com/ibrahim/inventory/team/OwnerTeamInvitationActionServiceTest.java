package com.ibrahim.inventory.team;

import com.ibrahim.inventory.common.enums.Role;
import com.ibrahim.inventory.common.enums.ShopStatus;
import com.ibrahim.inventory.common.enums.TeamInvitationStatus;
import com.ibrahim.inventory.common.enums.UserStatus;
import com.ibrahim.inventory.entity.Shop;
import com.ibrahim.inventory.exception.TeamInvitationException;
import com.ibrahim.inventory.team.dto.TeamInvitationActionResponse;
import com.ibrahim.inventory.user.AppUser;
import com.ibrahim.inventory.user.AppUserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;



class OwnerTeamInvitationActionServiceTest {

    private TeamInvitationPermissionService
            permissionService;

    private TeamInvitationRepository
            repository;

    private TeamInvitationTokenService
            tokenService;

    private TeamInvitationExpiryService
            expiryService;

    private TeamInvitationEmailService
            emailService;

    private OwnerTeamInvitationService
            service;

    private Shop shop;

    private AppUser owner;

    private TeamInvitationPermissionService.ManagerContext
            managerContext;

    @BeforeEach
    void setUp() {
        permissionService =
                mock(
                        TeamInvitationPermissionService.class
                );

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

        emailService =
                mock(
                        TeamInvitationEmailService.class
                );

        service =
                new OwnerTeamInvitationService(
                        permissionService,
                        new TeamInvitationInputNormalizer(),
                        mock(AppUserRepository.class),
                        repository,
                        tokenService,
                        expiryService,
                        emailService,
                        new TeamInvitationMapper()
                );

        shop =
                createShop();

        owner =
                createOwner(shop);

        managerContext =
                new TeamInvitationPermissionService
                        .ManagerContext(
                        owner,
                        shop
                );

        when(
                permissionService.requireOwner()
        ).thenReturn(
                managerContext
        );
    }

    @Test
    void ownerShouldResendPendingInvitation() {

        TeamInvitation invitation =
                createInvitation(
                        TeamInvitationStatus.PENDING
                );

        LocalDateTime newExpiresAt =
                LocalDateTime.now()
                        .plusHours(72);

        TeamInvitationTokenService.GeneratedInvitationToken
                generatedToken =
                new TeamInvitationTokenService
                        .GeneratedInvitationToken(
                        "new-raw-token",
                        "b".repeat(64),
                        newExpiresAt
                );

        when(
                repository
                        .findWithRelationsByIdAndShop_Id(
                                100L,
                                shop.getId()
                        )
        ).thenReturn(
                Optional.of(invitation)
        );

        when(
                expiryService
                        .isElapsedPendingInvitation(
                                invitation
                        )
        ).thenReturn(false);

        when(
                tokenService.generateToken()
        ).thenReturn(
                generatedToken
        );

        when(
                tokenService.getExpirationHours()
        ).thenReturn(72L);

        when(
                repository.save(
                        any(TeamInvitation.class)
                )
        ).thenAnswer(invocation ->
                invocation.getArgument(0)
        );

        TeamInvitationActionResponse response =
                service.resendInvitation(
                        100L
                );

        assertEquals(
                TeamInvitationStatus.PENDING,
                response.status()
        );

        assertEquals(
                newExpiresAt,
                response.expiresAt()
        );

        assertEquals(
                "ADMIN invitation resent successfully.",
                response.message()
        );

        assertEquals(
                "b".repeat(64),
                invitation.getTokenHash()
        );

        assertNull(
                invitation.getAcceptedAt()
        );

        assertNull(
                invitation.getDeclinedAt()
        );

        assertNull(
                invitation.getCancelledAt()
        );

        verify(permissionService)
                .validateOwnerInvitation(
                        managerContext,
                        invitation
                );

        verify(emailService)
                .resendTeamInvitation(
                        "rahman@example.com",
                        "Rahman",
                        Role.ADMIN,
                        "JavaShop",
                        "JavaIbu",
                        "Welcome to JavaShop.",
                        "new-raw-token",
                        72L
                );
    }

    @Test
    void ownerShouldResendExpiredInvitationAsPending() {

        TeamInvitation invitation =
                createInvitation(
                        TeamInvitationStatus.EXPIRED
                );

        TeamInvitationTokenService.GeneratedInvitationToken
                generatedToken =
                new TeamInvitationTokenService
                        .GeneratedInvitationToken(
                        "renewed-raw-token",
                        "c".repeat(64),
                        LocalDateTime.now()
                                .plusHours(72)
                );

        when(
                repository
                        .findWithRelationsByIdAndShop_Id(
                                100L,
                                shop.getId()
                        )
        ).thenReturn(
                Optional.of(invitation)
        );

        when(
                tokenService.generateToken()
        ).thenReturn(
                generatedToken
        );

        when(
                tokenService.getExpirationHours()
        ).thenReturn(72L);

        when(
                repository.save(
                        any(TeamInvitation.class)
                )
        ).thenAnswer(invocation ->
                invocation.getArgument(0)
        );

        TeamInvitationActionResponse response =
                service.resendInvitation(
                        100L
                );

        assertEquals(
                TeamInvitationStatus.PENDING,
                response.status()
        );

        assertEquals(
                TeamInvitationStatus.PENDING,
                invitation.getStatus()
        );

        verify(emailService)
                .resendTeamInvitation(
                        "rahman@example.com",
                        "Rahman",
                        Role.ADMIN,
                        "JavaShop",
                        "JavaIbu",
                        "Welcome to JavaShop.",
                        "renewed-raw-token",
                        72L
                );
    }

    @Test
    void acceptedInvitationShouldNotBeResent() {

        TeamInvitation invitation =
                createInvitation(
                        TeamInvitationStatus.ACCEPTED
                );

        when(
                repository
                        .findWithRelationsByIdAndShop_Id(
                                100L,
                                shop.getId()
                        )
        ).thenReturn(
                Optional.of(invitation)
        );

        TeamInvitationException exception =
                assertThrows(
                        TeamInvitationException.class,
                        () ->
                                service.resendInvitation(
                                        100L
                                )
                );

        assertEquals(
                "An accepted invitation cannot be resent",
                exception.getMessage()
        );

        verify(
                tokenService,
                never()
        ).generateToken();

        verify(
                emailService,
                never()
        ).resendTeamInvitation(
                any(),
                any(),
                any(),
                any(),
                any(),
                any(),
                any(),
                anyLong()
        );
    }

    @Test
    void cancelledInvitationShouldNotBeResent() {

        TeamInvitation invitation =
                createInvitation(
                        TeamInvitationStatus.CANCELLED
                );

        when(
                repository
                        .findWithRelationsByIdAndShop_Id(
                                100L,
                                shop.getId()
                        )
        ).thenReturn(
                Optional.of(invitation)
        );

        TeamInvitationException exception =
                assertThrows(
                        TeamInvitationException.class,
                        () ->
                                service.resendInvitation(
                                        100L
                                )
                );

        assertEquals(
                "A cancelled invitation cannot be resent",
                exception.getMessage()
        );

        verify(
                repository,
                never()
        ).save(
                any(TeamInvitation.class)
        );
    }

    @Test
    void ownerShouldCancelPendingInvitation() {

        TeamInvitation invitation =
                createInvitation(
                        TeamInvitationStatus.PENDING
                );

        TeamInvitationTokenService.GeneratedInvitationToken
                invalidationToken =
                new TeamInvitationTokenService
                        .GeneratedInvitationToken(
                        "discarded-raw-token",
                        "d".repeat(64),
                        LocalDateTime.now()
                                .plusHours(72)
                );

        when(
                repository
                        .findWithRelationsByIdAndShop_Id(
                                100L,
                                shop.getId()
                        )
        ).thenReturn(
                Optional.of(invitation)
        );

        when(
                expiryService
                        .isElapsedPendingInvitation(
                                invitation
                        )
        ).thenReturn(false);

        when(
                tokenService.generateToken()
        ).thenReturn(
                invalidationToken
        );

        when(
                repository.save(
                        any(TeamInvitation.class)
                )
        ).thenAnswer(invocation ->
                invocation.getArgument(0)
        );

        TeamInvitationActionResponse response =
                service.cancelInvitation(
                        100L
                );

        assertEquals(
                TeamInvitationStatus.CANCELLED,
                response.status()
        );

        assertEquals(
                "Team invitation cancelled successfully.",
                response.message()
        );

        assertEquals(
                "d".repeat(64),
                invitation.getTokenHash()
        );

        assertTrue(
                invitation.getCancelledAt()
                        .isBefore(
                                LocalDateTime.now()
                                        .plusSeconds(1)
                        )
        );

        verify(permissionService)
                .validateOwnerInvitation(
                        managerContext,
                        invitation
                );

        verify(repository)
                .save(
                        invitation
                );

        verify(
                emailService,
                never()
        ).resendTeamInvitation(
                any(),
                any(),
                any(),
                any(),
                any(),
                any(),
                any(),
                anyLong()
        );
    }

    @Test
    void expiredInvitationShouldNotBeCancelled() {

        TeamInvitation invitation =
                createInvitation(
                        TeamInvitationStatus.EXPIRED
                );

        when(
                repository
                        .findWithRelationsByIdAndShop_Id(
                                100L,
                                shop.getId()
                        )
        ).thenReturn(
                Optional.of(invitation)
        );

        TeamInvitationException exception =
                assertThrows(
                        TeamInvitationException.class,
                        () ->
                                service.cancelInvitation(
                                        100L
                                )
                );

        assertEquals(
                "An expired invitation cannot be cancelled",
                exception.getMessage()
        );

        verify(
                repository,
                never()
        ).save(
                any(TeamInvitation.class)
        );
    }

    @Test
    void invitationFromAnotherShopShouldAppearNotFound() {

        when(
                repository
                        .findWithRelationsByIdAndShop_Id(
                                900L,
                                shop.getId()
                        )
        ).thenReturn(
                Optional.empty()
        );

        TeamInvitationException exception =
                assertThrows(
                        TeamInvitationException.class,
                        () ->
                                service.resendInvitation(
                                        900L
                                )
                );

        assertEquals(
                "Team invitation not found",
                exception.getMessage()
        );
    }

    @Test
    void invalidInvitationIdShouldBeRejected() {

        TeamInvitationException exception =
                assertThrows(
                        TeamInvitationException.class,
                        () ->
                                service.cancelInvitation(
                                        0L
                                )
                );

        assertEquals(
                "Team invitation ID must be greater than zero",
                exception.getMessage()
        );

        verify(
                repository,
                never()
        ).findWithRelationsByIdAndShop_Id(
                any(),
                any()
        );
    }

    private TeamInvitation createInvitation(
            TeamInvitationStatus status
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
                Role.ADMIN
        );
        invitation.setTokenHash(
                "a".repeat(64)
        );
        invitation.setStatus(
                status
        );
        invitation.setInvitedByUser(
                owner
        );
        invitation.setMessage(
                "Welcome to JavaShop."
        );
        invitation.setExpiresAt(
                LocalDateTime.now()
                        .plusHours(24)
        );

        return invitation;
    }

    private Shop createShop() {
        Shop createdShop =
                new Shop();

        createdShop.setId(10L);
        createdShop.setName(
                "JavaShop"
        );
        createdShop.setStatus(
                ShopStatus.TRIAL
        );

        return createdShop;
    }

    private AppUser createOwner(
            Shop ownerShop
    ) {
        AppUser createdOwner =
                new AppUser();

        createdOwner.setId(1L);
        createdOwner.setName(
                "JavaIbu"
        );
        createdOwner.setEmail(
                "owner@example.com"
        );
        createdOwner.setRole(
                Role.OWNER
        );
        createdOwner.setStatus(
                UserStatus.ACTIVE
        );
        createdOwner.setShop(
                ownerShop
        );
        createdOwner.setTokenVersion(0);
        createdOwner.setFailedLoginAttempts(0);

        return createdOwner;
    }
}