package com.ibrahim.inventory.team;

import com.ibrahim.inventory.common.enums.Role;
import com.ibrahim.inventory.common.enums.ShopStatus;
import com.ibrahim.inventory.common.enums.TeamInvitationStatus;
import com.ibrahim.inventory.common.enums.UserStatus;
import com.ibrahim.inventory.entity.Shop;
import com.ibrahim.inventory.exception.EmailSendException;
import com.ibrahim.inventory.exception.TeamInvitationException;
import com.ibrahim.inventory.team.dto.DeclineTeamInvitationRequest;
import com.ibrahim.inventory.team.dto.TeamInvitationDeclinedResponse;
import com.ibrahim.inventory.user.AppUser;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class TeamInvitationDeclineServiceTest {

    private PublicTeamInvitationService
            publicTeamInvitationService;

    private TeamInvitationRepository
            teamInvitationRepository;

    private TeamInvitationTokenService
            tokenService;

    private TeamInvitationEmailService
            emailService;

    private TeamInvitationDeclineService
            service;

    private Shop shop;

    private AppUser owner;

    @BeforeEach
    void setUp() {
        publicTeamInvitationService =
                mock(
                        PublicTeamInvitationService.class
                );

        teamInvitationRepository =
                mock(
                        TeamInvitationRepository.class
                );

        tokenService =
                mock(
                        TeamInvitationTokenService.class
                );

        emailService =
                mock(
                        TeamInvitationEmailService.class
                );

        service =
                new TeamInvitationDeclineService(
                        publicTeamInvitationService,
                        teamInvitationRepository,
                        tokenService,
                        emailService
                );

        shop =
                createShop();

        owner =
                createOwner();
    }

    @Test
    void validPendingInvitationShouldBeDeclinedAndManagerNotified() {

        TeamInvitation invitation =
                createInvitation();

        DeclineTeamInvitationRequest request =
                new DeclineTeamInvitationRequest(
                        "raw-decline-token"
                );

        TeamInvitationTokenService.GeneratedInvitationToken
                invalidationToken =
                new TeamInvitationTokenService
                        .GeneratedInvitationToken(
                        "discarded-raw-token",
                        "b".repeat(64),
                        LocalDateTime.now()
                                .plusHours(72)
                );

        when(
                publicTeamInvitationService
                        .findInvitationByRawToken(
                                "raw-decline-token"
                        )
        ).thenReturn(
                invitation
        );

        when(
                tokenService.generateToken()
        ).thenReturn(
                invalidationToken
        );

        when(
                teamInvitationRepository.save(
                        any(TeamInvitation.class)
                )
        ).thenAnswer(invocation ->
                invocation.getArgument(0)
        );

        TeamInvitationDeclinedResponse response =
                service.declineInvitation(
                        request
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
                TeamInvitationStatus.DECLINED,
                response.status()
        );

        assertNotNull(
                response.declinedAt()
        );

        assertEquals(
                "Team invitation declined successfully.",
                response.message()
        );

        assertEquals(
                TeamInvitationStatus.DECLINED,
                invitation.getStatus()
        );

        assertEquals(
                "b".repeat(64),
                invitation.getTokenHash()
        );

        assertNotNull(
                invitation.getDeclinedAt()
        );

        assertNull(
                invitation.getAcceptedAt()
        );

        assertNull(
                invitation.getCancelledAt()
        );

        assertNull(
                invitation.getCreatedUser()
        );

        verify(
                publicTeamInvitationService
        ).validateInvitationState(
                invitation
        );

        verify(
                publicTeamInvitationService
        ).validateInvitationIntegrity(
                invitation
        );

        verify(
                teamInvitationRepository
        ).save(
                invitation
        );

        verify(
                emailService
        ).sendInvitationDeclinedNotification(
                "owner@example.com",
                "JavaIbu",
                "Rahman",
                "rahman@example.com",
                Role.ADMIN,
                "JavaShop"
        );
    }

    @Test
    void emailFailureShouldNotReverseCompletedDecline() {

        TeamInvitation invitation =
                createInvitation();

        DeclineTeamInvitationRequest request =
                new DeclineTeamInvitationRequest(
                        "raw-decline-token"
                );

        TeamInvitationTokenService.GeneratedInvitationToken
                invalidationToken =
                new TeamInvitationTokenService
                        .GeneratedInvitationToken(
                        "discarded-raw-token",
                        "c".repeat(64),
                        LocalDateTime.now()
                                .plusHours(72)
                );

        when(
                publicTeamInvitationService
                        .findInvitationByRawToken(
                                "raw-decline-token"
                        )
        ).thenReturn(
                invitation
        );

        when(
                tokenService.generateToken()
        ).thenReturn(
                invalidationToken
        );

        when(
                teamInvitationRepository.save(
                        any(TeamInvitation.class)
                )
        ).thenAnswer(invocation ->
                invocation.getArgument(0)
        );

        doThrow(
                new EmailSendException(
                        "SMTP unavailable"
                )
        ).when(
                emailService
        ).sendInvitationDeclinedNotification(
                "owner@example.com",
                "JavaIbu",
                "Rahman",
                "rahman@example.com",
                Role.ADMIN,
                "JavaShop"
        );

        TeamInvitationDeclinedResponse response =
                service.declineInvitation(
                        request
                );

        assertEquals(
                TeamInvitationStatus.DECLINED,
                response.status()
        );

        assertEquals(
                TeamInvitationStatus.DECLINED,
                invitation.getStatus()
        );

        assertEquals(
                "c".repeat(64),
                invitation.getTokenHash()
        );

        assertNotNull(
                invitation.getDeclinedAt()
        );

        verify(
                teamInvitationRepository
        ).save(
                invitation
        );

        verify(
                emailService
        ).sendInvitationDeclinedNotification(
                "owner@example.com",
                "JavaIbu",
                "Rahman",
                "rahman@example.com",
                Role.ADMIN,
                "JavaShop"
        );
    }

    @Test
    void missingManagerShouldStillCompleteDeclineWithoutSendingEmail() {

        TeamInvitation invitation =
                createInvitation();

        invitation.setInvitedByUser(
                null
        );

        DeclineTeamInvitationRequest request =
                new DeclineTeamInvitationRequest(
                        "raw-decline-token"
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
                publicTeamInvitationService
                        .findInvitationByRawToken(
                                "raw-decline-token"
                        )
        ).thenReturn(
                invitation
        );

        when(
                tokenService.generateToken()
        ).thenReturn(
                invalidationToken
        );

        when(
                teamInvitationRepository.save(
                        any(TeamInvitation.class)
                )
        ).thenAnswer(invocation ->
                invocation.getArgument(0)
        );

        TeamInvitationDeclinedResponse response =
                service.declineInvitation(
                        request
                );

        assertEquals(
                TeamInvitationStatus.DECLINED,
                response.status()
        );

        assertEquals(
                "d".repeat(64),
                invitation.getTokenHash()
        );

        verify(
                teamInvitationRepository
        ).save(
                invitation
        );

        verify(
                emailService,
                never()
        ).sendInvitationDeclinedNotification(
                any(),
                any(),
                any(),
                any(),
                any(),
                any()
        );
    }

    @Test
    void nullRequestShouldBeRejected() {

        TeamInvitationException exception =
                assertThrows(
                        TeamInvitationException.class,
                        () ->
                                service.declineInvitation(
                                        null
                                )
                );

        assertEquals(
                "Team invitation decline request is required",
                exception.getMessage()
        );

        verify(
                publicTeamInvitationService,
                never()
        ).findInvitationByRawToken(
                any()
        );

        verify(
                emailService,
                never()
        ).sendInvitationDeclinedNotification(
                any(),
                any(),
                any(),
                any(),
                any(),
                any()
        );
    }

    @Test
    void blankTokenShouldBeRejected() {

        DeclineTeamInvitationRequest request =
                new DeclineTeamInvitationRequest(
                        "   "
                );

        TeamInvitationException exception =
                assertThrows(
                        TeamInvitationException.class,
                        () ->
                                service.declineInvitation(
                                        request
                                )
                );

        assertEquals(
                "Invitation token is required",
                exception.getMessage()
        );

        verify(
                publicTeamInvitationService,
                never()
        ).findInvitationByRawToken(
                any()
        );

        verify(
                emailService,
                never()
        ).sendInvitationDeclinedNotification(
                any(),
                any(),
                any(),
                any(),
                any(),
                any()
        );
    }

    @Test
    void invalidInvitationStateShouldStopDecline() {

        TeamInvitation invitation =
                createInvitation();

        DeclineTeamInvitationRequest request =
                new DeclineTeamInvitationRequest(
                        "used-token"
                );

        when(
                publicTeamInvitationService
                        .findInvitationByRawToken(
                                "used-token"
                        )
        ).thenReturn(
                invitation
        );

        TeamInvitationException stateException =
                TeamInvitationException.conflict(
                        "Team invitation has already been used or is no longer available"
                );

        doThrow(
                stateException
        ).when(
                publicTeamInvitationService
        ).validateInvitationState(
                invitation
        );

        TeamInvitationException exception =
                assertThrows(
                        TeamInvitationException.class,
                        () ->
                                service.declineInvitation(
                                        request
                                )
                );

        assertEquals(
                "Team invitation has already been used or is no longer available",
                exception.getMessage()
        );

        verify(
                tokenService,
                never()
        ).generateToken();

        verify(
                teamInvitationRepository,
                never()
        ).save(
                any(TeamInvitation.class)
        );

        verify(
                emailService,
                never()
        ).sendInvitationDeclinedNotification(
                any(),
                any(),
                any(),
                any(),
                any(),
                any()
        );
    }

    @Test
    void invitationWithCreatedUserShouldBeRejected() {

        TeamInvitation invitation =
                createInvitation();

        AppUser createdUser =
                new AppUser();

        createdUser.setId(50L);
        createdUser.setName("Rahman");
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

        DeclineTeamInvitationRequest request =
                new DeclineTeamInvitationRequest(
                        "created-user-token"
                );

        when(
                publicTeamInvitationService
                        .findInvitationByRawToken(
                                "created-user-token"
                        )
        ).thenReturn(
                invitation
        );

        TeamInvitationException exception =
                assertThrows(
                        TeamInvitationException.class,
                        () ->
                                service.declineInvitation(
                                        request
                                )
                );

        assertEquals(
                "Team invitation has already created an account",
                exception.getMessage()
        );

        verify(
                tokenService,
                never()
        ).generateToken();

        verify(
                teamInvitationRepository,
                never()
        ).save(
                any(TeamInvitation.class)
        );

        verify(
                emailService,
                never()
        ).sendInvitationDeclinedNotification(
                any(),
                any(),
                any(),
                any(),
                any(),
                any()
        );
    }

    private TeamInvitation createInvitation() {

        TeamInvitation invitation =
                new TeamInvitation();

        invitation.setId(
                100L
        );

        invitation.setShop(
                shop
        );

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
                TeamInvitationStatus.PENDING
        );

        invitation.setInvitedByUser(
                owner
        );

        invitation.setExpiresAt(
                LocalDateTime.now()
                        .plusHours(72)
        );

        invitation.setCreatedUser(
                null
        );

        return invitation;
    }

    private Shop createShop() {

        Shop createdShop =
                new Shop();

        createdShop.setId(
                10L
        );

        createdShop.setName(
                "JavaShop"
        );

        createdShop.setStatus(
                ShopStatus.TRIAL
        );

        return createdShop;
    }

    private AppUser createOwner() {

        AppUser createdOwner =
                new AppUser();

        createdOwner.setId(
                1L
        );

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
                shop
        );

        createdOwner.setTokenVersion(
                0
        );

        createdOwner.setFailedLoginAttempts(
                0
        );

        return createdOwner;
    }
}