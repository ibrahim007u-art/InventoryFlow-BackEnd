package com.ibrahim.inventory.team;

import com.ibrahim.inventory.common.enums.Role;
import com.ibrahim.inventory.common.enums.ShopStatus;
import com.ibrahim.inventory.common.enums.TeamInvitationStatus;
import com.ibrahim.inventory.common.enums.UserStatus;
import com.ibrahim.inventory.entity.Shop;
import com.ibrahim.inventory.exception.EmailAlreadyExistsException;
import com.ibrahim.inventory.exception.EmailSendException;
import com.ibrahim.inventory.exception.TeamInvitationException;
import com.ibrahim.inventory.team.dto.AcceptTeamInvitationRequest;
import com.ibrahim.inventory.team.dto.TeamInvitationAcceptedResponse;
import com.ibrahim.inventory.user.AppUser;
import com.ibrahim.inventory.user.AppUserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.lang.reflect.Field;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class TeamInvitationAcceptanceServiceTest {

    private PublicTeamInvitationService
            publicTeamInvitationService;

    private TeamInvitationRepository
            teamInvitationRepository;

    private AppUserRepository
            appUserRepository;

    private PasswordEncoder
            passwordEncoder;

    private TeamInvitationEmailService
            emailService;

    private TeamInvitationAcceptanceService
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

        appUserRepository =
                mock(
                        AppUserRepository.class
                );

        passwordEncoder =
                mock(
                        PasswordEncoder.class
                );

        emailService =
                mock(
                        TeamInvitationEmailService.class
                );

        service =
                new TeamInvitationAcceptanceService(
                        publicTeamInvitationService,
                        teamInvitationRepository,
                        appUserRepository,
                        passwordEncoder,
                        emailService
                );

        shop =
                createShop();

        owner =
                createManager(
                        1L,
                        "JavaIbu",
                        "owner@example.com",
                        Role.OWNER
                );
    }

    @Test
    void acceptanceRequestShouldExposeOnlyTokenAndPasswordFields() {

        Set<String> declaredFieldNames =
                Arrays.stream(
                                AcceptTeamInvitationRequest.class
                                        .getDeclaredFields()
                        )
                        .filter(field ->
                                !field.isSynthetic()
                        )
                        .map(
                                Field::getName
                        )
                        .collect(
                                Collectors.toSet()
                        );

        assertEquals(
                Set.of(
                        "token",
                        "newPassword",
                        "confirmNewPassword"
                ),
                declaredFieldNames
        );

        assertFalse(
                declaredFieldNames.contains(
                        "name"
                )
        );

        assertFalse(
                declaredFieldNames.contains(
                        "email"
                )
        );

        assertFalse(
                declaredFieldNames.contains(
                        "role"
                )
        );

        assertFalse(
                declaredFieldNames.contains(
                        "shopId"
                )
        );

        assertFalse(
                declaredFieldNames.contains(
                        "status"
                )
        );
    }

    @Test
    void validAdminInvitationShouldCreatePendingActivationUser() {

        TeamInvitation invitation =
                createInvitation(
                        Role.ADMIN,
                        owner
                );

        AcceptTeamInvitationRequest request =
                createAcceptanceRequest(
                        "raw-team-token",
                        "Strong@123",
                        "Strong@123"
                );

        arrangeInvitationLookup(
                "raw-team-token",
                invitation
        );

        arrangeSuccessfulUserCreation(
                50L,
                "$2a$encoded-password"
        );

        TeamInvitationAcceptedResponse response =
                service.acceptInvitation(
                        request
                );

        assertEquals(
                100L,
                response.invitationId()
        );

        assertEquals(
                50L,
                response.userId()
        );

        assertEquals(
                "Rahman",
                response.name()
        );

        assertEquals(
                "rahman@example.com",
                response.email()
        );

        assertEquals(
                Role.ADMIN,
                response.role()
        );

        assertEquals(
                UserStatus.PENDING_ACTIVATION,
                response.userStatus()
        );

        assertEquals(
                10L,
                response.shopId()
        );

        assertEquals(
                "JavaShop",
                response.shopName()
        );

        assertEquals(
                TeamInvitationStatus.ACCEPTED,
                response.invitationStatus()
        );

        assertNotNull(
                response.acceptedAt()
        );

        ArgumentCaptor<AppUser> userCaptor =
                ArgumentCaptor.forClass(
                        AppUser.class
                );

        verify(
                appUserRepository
        ).save(
                userCaptor.capture()
        );

        AppUser savedUser =
                userCaptor.getValue();

        assertEquals(
                "Rahman",
                savedUser.getName()
        );

        assertEquals(
                "rahman@example.com",
                savedUser.getEmail()
        );

        assertEquals(
                "$2a$encoded-password",
                savedUser.getPassword()
        );

        assertEquals(
                Role.ADMIN,
                savedUser.getRole()
        );

        assertEquals(
                UserStatus.PENDING_ACTIVATION,
                savedUser.getStatus()
        );

        assertEquals(
                shop,
                savedUser.getShop()
        );

        assertEquals(
                0,
                savedUser.getTokenVersion()
        );

        assertEquals(
                0,
                savedUser.getFailedLoginAttempts()
        );

        assertNull(
                savedUser.getLockedUntil()
        );

        assertNull(
                savedUser.getLastLoginAt()
        );

        assertNotNull(
                savedUser.getPasswordChangedAt()
        );

        assertEquals(
                TeamInvitationStatus.ACCEPTED,
                invitation.getStatus()
        );

        assertEquals(
                savedUser,
                invitation.getCreatedUser()
        );

        assertNotNull(
                invitation.getAcceptedAt()
        );

        assertNull(
                invitation.getDeclinedAt()
        );

        assertNull(
                invitation.getCancelledAt()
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
        ).sendInvitationAcceptedNotification(
                "owner@example.com",
                "JavaIbu",
                "Rahman",
                "rahman@example.com",
                Role.ADMIN,
                "JavaShop"
        );
    }

    @Test
    void managerNotificationFailureShouldNotReverseAcceptance() {

        TeamInvitation invitation =
                createInvitation(
                        Role.ADMIN,
                        owner
                );

        AcceptTeamInvitationRequest request =
                createAcceptanceRequest(
                        "notification-failure-token",
                        "Strong@123",
                        "Strong@123"
                );

        arrangeInvitationLookup(
                "notification-failure-token",
                invitation
        );

        arrangeSuccessfulUserCreation(
                53L,
                "$2a$notification-failure-password"
        );

        doThrow(
                new EmailSendException(
                        "SMTP unavailable"
                )
        ).when(
                emailService
        ).sendInvitationAcceptedNotification(
                "owner@example.com",
                "JavaIbu",
                "Rahman",
                "rahman@example.com",
                Role.ADMIN,
                "JavaShop"
        );

        TeamInvitationAcceptedResponse response =
                service.acceptInvitation(
                        request
                );

        assertEquals(
                53L,
                response.userId()
        );

        assertEquals(
                UserStatus.PENDING_ACTIVATION,
                response.userStatus()
        );

        assertEquals(
                TeamInvitationStatus.ACCEPTED,
                response.invitationStatus()
        );

        assertEquals(
                TeamInvitationStatus.ACCEPTED,
                invitation.getStatus()
        );

        assertNotNull(
                invitation.getAcceptedAt()
        );

        assertNotNull(
                invitation.getCreatedUser()
        );

        assertEquals(
                53L,
                invitation.getCreatedUser()
                        .getId()
        );

        verify(
                appUserRepository
        ).save(
                any(AppUser.class)
        );

        verify(
                teamInvitationRepository
        ).save(
                invitation
        );

        verify(
                emailService
        ).sendInvitationAcceptedNotification(
                "owner@example.com",
                "JavaIbu",
                "Rahman",
                "rahman@example.com",
                Role.ADMIN,
                "JavaShop"
        );
    }

    @Test
    void missingInvitingManagerShouldNotReverseAcceptance() {

        TeamInvitation invitation =
                createInvitation(
                        Role.ADMIN,
                        null
                );

        AcceptTeamInvitationRequest request =
                createAcceptanceRequest(
                        "missing-manager-token",
                        "Strong@123",
                        "Strong@123"
                );

        arrangeInvitationLookup(
                "missing-manager-token",
                invitation
        );

        arrangeSuccessfulUserCreation(
                54L,
                "$2a$missing-manager-password"
        );

        TeamInvitationAcceptedResponse response =
                service.acceptInvitation(
                        request
                );

        assertEquals(
                54L,
                response.userId()
        );

        assertEquals(
                UserStatus.PENDING_ACTIVATION,
                response.userStatus()
        );

        assertEquals(
                TeamInvitationStatus.ACCEPTED,
                response.invitationStatus()
        );

        assertEquals(
                TeamInvitationStatus.ACCEPTED,
                invitation.getStatus()
        );

        assertNotNull(
                invitation.getAcceptedAt()
        );

        assertNotNull(
                invitation.getCreatedUser()
        );

        verify(
                appUserRepository
        ).save(
                any(AppUser.class)
        );

        verify(
                teamInvitationRepository
        ).save(
                invitation
        );

        verify(
                emailService,
                never()
        ).sendInvitationAcceptedNotification(
                any(),
                any(),
                any(),
                any(),
                any(),
                any()
        );
    }

    @Test
    void validStaffInvitationShouldCreateStaffUser() {

        AppUser admin =
                createManager(
                        2L,
                        "Shop Admin",
                        "admin@example.com",
                        Role.ADMIN
                );

        TeamInvitation invitation =
                createInvitation(
                        Role.STAFF,
                        admin
                );

        AcceptTeamInvitationRequest request =
                createAcceptanceRequest(
                        "staff-token",
                        "Staff@123",
                        "Staff@123"
                );

        arrangeInvitationLookup(
                "staff-token",
                invitation
        );

        arrangeSuccessfulUserCreation(
                51L,
                "$2a$staff-password"
        );

        TeamInvitationAcceptedResponse response =
                service.acceptInvitation(
                        request
                );

        assertEquals(
                Role.STAFF,
                response.role()
        );

        assertEquals(
                UserStatus.PENDING_ACTIVATION,
                response.userStatus()
        );

        assertEquals(
                shop.getId(),
                response.shopId()
        );

        verify(
                emailService
        ).sendInvitationAcceptedNotification(
                "admin@example.com",
                "Shop Admin",
                "Rahman",
                "rahman@example.com",
                Role.STAFF,
                "JavaShop"
        );
    }

    @Test
    void invitationIdentityRoleAndShopShouldRemainAuthoritative() {

        TeamInvitation invitation =
                createInvitation(
                        Role.STAFF,
                        owner
                );

        invitation.setInvitedName(
                "  Backend Controlled Name  "
        );

        invitation.setInvitedEmail(
                "  BACKEND.USER@EXAMPLE.COM  "
        );

        AcceptTeamInvitationRequest request =
                createAcceptanceRequest(
                        "authority-token",
                        "Strong@123",
                        "Strong@123"
                );

        arrangeInvitationLookup(
                "authority-token",
                invitation
        );

        when(
                appUserRepository.existsByEmail(
                        "backend.user@example.com"
                )
        ).thenReturn(
                false
        );

        when(
                passwordEncoder.encode(
                        "Strong@123"
                )
        ).thenReturn(
                "$2a$authority-password"
        );

        when(
                appUserRepository.save(
                        any(AppUser.class)
                )
        ).thenAnswer(invocation -> {

            AppUser savedUser =
                    invocation.getArgument(
                            0
                    );

            savedUser.setId(
                    52L
            );

            return savedUser;
        });

        when(
                teamInvitationRepository.save(
                        any(TeamInvitation.class)
                )
        ).thenAnswer(invocation ->
                invocation.getArgument(
                        0
                )
        );

        service.acceptInvitation(
                request
        );

        ArgumentCaptor<AppUser> userCaptor =
                ArgumentCaptor.forClass(
                        AppUser.class
                );

        verify(
                appUserRepository
        ).save(
                userCaptor.capture()
        );

        AppUser savedUser =
                userCaptor.getValue();

        assertEquals(
                "Backend Controlled Name",
                savedUser.getName()
        );

        assertEquals(
                "backend.user@example.com",
                savedUser.getEmail()
        );

        assertEquals(
                Role.STAFF,
                savedUser.getRole()
        );

        assertEquals(
                shop,
                savedUser.getShop()
        );

        assertEquals(
                UserStatus.PENDING_ACTIVATION,
                savedUser.getStatus()
        );

        verify(
                appUserRepository
        ).existsByEmail(
                "backend.user@example.com"
        );
    }

    @Test
    void invitationIntegrityFailureShouldStopAccountCreation() {

        TeamInvitation invitation =
                createInvitation(
                        Role.ADMIN,
                        owner
                );

        AcceptTeamInvitationRequest request =
                createAcceptanceRequest(
                        "integrity-token",
                        "Strong@123",
                        "Strong@123"
                );

        arrangeInvitationLookup(
                "integrity-token",
                invitation
        );

        TeamInvitationException integrityException =
                TeamInvitationException.forbidden(
                        "Team invitation Shop relationship is invalid"
                );

        doThrow(
                integrityException
        ).when(
                publicTeamInvitationService
        ).validateInvitationIntegrity(
                invitation
        );

        TeamInvitationException exception =
                assertThrows(
                        TeamInvitationException.class,
                        () ->
                                service.acceptInvitation(
                                        request
                                )
                );

        assertEquals(
                "Team invitation Shop relationship is invalid",
                exception.getMessage()
        );

        verify(
                appUserRepository,
                never()
        ).existsByEmail(
                any()
        );

        verify(
                passwordEncoder,
                never()
        ).encode(
                any()
        );

        verify(
                appUserRepository,
                never()
        ).save(
                any(AppUser.class)
        );

        verify(
                teamInvitationRepository,
                never()
        ).save(
                any(TeamInvitation.class)
        );

        verify(
                emailService,
                never()
        ).sendInvitationAcceptedNotification(
                any(),
                any(),
                any(),
                any(),
                any(),
                any()
        );
    }

    @Test
    void passwordMismatchShouldBeRejected() {

        TeamInvitation invitation =
                createInvitation(
                        Role.ADMIN,
                        owner
                );

        AcceptTeamInvitationRequest request =
                createAcceptanceRequest(
                        "raw-team-token",
                        "Strong@123",
                        "Different@123"
                );

        arrangeInvitationLookup(
                "raw-team-token",
                invitation
        );

        TeamInvitationException exception =
                assertThrows(
                        TeamInvitationException.class,
                        () ->
                                service.acceptInvitation(
                                        request
                                )
                );

        assertEquals(
                "New password and confirmation do not match",
                exception.getMessage()
        );

        verify(
                appUserRepository,
                never()
        ).save(
                any(AppUser.class)
        );

        verify(
                teamInvitationRepository,
                never()
        ).save(
                any(TeamInvitation.class)
        );

        verify(
                emailService,
                never()
        ).sendInvitationAcceptedNotification(
                any(),
                any(),
                any(),
                any(),
                any(),
                any()
        );
    }

    @Test
    void existingEmailShouldBeRejected() {

        TeamInvitation invitation =
                createInvitation(
                        Role.ADMIN,
                        owner
                );

        AcceptTeamInvitationRequest request =
                createAcceptanceRequest(
                        "raw-team-token",
                        "Strong@123",
                        "Strong@123"
                );

        arrangeInvitationLookup(
                "raw-team-token",
                invitation
        );

        when(
                appUserRepository.existsByEmail(
                        "rahman@example.com"
                )
        ).thenReturn(
                true
        );

        assertThrows(
                EmailAlreadyExistsException.class,
                () ->
                        service.acceptInvitation(
                                request
                        )
        );

        verify(
                passwordEncoder,
                never()
        ).encode(
                any()
        );

        verify(
                appUserRepository,
                never()
        ).save(
                any(AppUser.class)
        );

        verify(
                teamInvitationRepository,
                never()
        ).save(
                any(TeamInvitation.class)
        );

        verify(
                emailService,
                never()
        ).sendInvitationAcceptedNotification(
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
                                service.acceptInvitation(
                                        null
                                )
                );

        assertEquals(
                "Team invitation acceptance request is required",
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
        ).sendInvitationAcceptedNotification(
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

        AcceptTeamInvitationRequest request =
                createAcceptanceRequest(
                        "   ",
                        "Strong@123",
                        "Strong@123"
                );

        TeamInvitationException exception =
                assertThrows(
                        TeamInvitationException.class,
                        () ->
                                service.acceptInvitation(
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
        ).sendInvitationAcceptedNotification(
                any(),
                any(),
                any(),
                any(),
                any(),
                any()
        );
    }

    @Test
    void blankNewPasswordShouldBeRejected() {

        AcceptTeamInvitationRequest request =
                createAcceptanceRequest(
                        "raw-team-token",
                        "   ",
                        "Strong@123"
                );

        TeamInvitationException exception =
                assertThrows(
                        TeamInvitationException.class,
                        () ->
                                service.acceptInvitation(
                                        request
                                )
                );

        assertEquals(
                "New password is required",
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
        ).sendInvitationAcceptedNotification(
                any(),
                any(),
                any(),
                any(),
                any(),
                any()
        );
    }

    @Test
    void blankPasswordConfirmationShouldBeRejected() {

        AcceptTeamInvitationRequest request =
                createAcceptanceRequest(
                        "raw-team-token",
                        "Strong@123",
                        "   "
                );

        TeamInvitationException exception =
                assertThrows(
                        TeamInvitationException.class,
                        () ->
                                service.acceptInvitation(
                                        request
                                )
                );

        assertEquals(
                "Password confirmation is required",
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
        ).sendInvitationAcceptedNotification(
                any(),
                any(),
                any(),
                any(),
                any(),
                any()
        );
    }

    @Test
    void invalidInvitationStateShouldStopAccountCreation() {

        TeamInvitation invitation =
                createInvitation(
                        Role.ADMIN,
                        owner
                );

        AcceptTeamInvitationRequest request =
                createAcceptanceRequest(
                        "used-token",
                        "Strong@123",
                        "Strong@123"
                );

        arrangeInvitationLookup(
                "used-token",
                invitation
        );

        TeamInvitationException invalidState =
                TeamInvitationException.conflict(
                        "Team invitation has already been used or is no longer available"
                );

        doThrow(
                invalidState
        ).when(
                publicTeamInvitationService
        ).validateInvitationState(
                invitation
        );

        TeamInvitationException exception =
                assertThrows(
                        TeamInvitationException.class,
                        () ->
                                service.acceptInvitation(
                                        request
                                )
                );

        assertEquals(
                "Team invitation has already been used or is no longer available",
                exception.getMessage()
        );

        verify(
                publicTeamInvitationService,
                never()
        ).validateInvitationIntegrity(
                invitation
        );

        verify(
                appUserRepository,
                never()
        ).save(
                any(AppUser.class)
        );

        verify(
                teamInvitationRepository,
                never()
        ).save(
                any(TeamInvitation.class)
        );

        verify(
                emailService,
                never()
        ).sendInvitationAcceptedNotification(
                any(),
                any(),
                any(),
                any(),
                any(),
                any()
        );
    }

    private void arrangeInvitationLookup(
            String rawToken,
            TeamInvitation invitation
    ) {
        when(
                publicTeamInvitationService
                        .findInvitationByRawToken(
                                rawToken
                        )
        ).thenReturn(
                invitation
        );
    }

    private void arrangeSuccessfulUserCreation(
            Long generatedUserId,
            String encodedPassword
    ) {
        when(
                appUserRepository.existsByEmail(
                        "rahman@example.com"
                )
        ).thenReturn(
                false
        );

        when(
                passwordEncoder.encode(
                        any()
                )
        ).thenReturn(
                encodedPassword
        );

        when(
                appUserRepository.save(
                        any(AppUser.class)
                )
        ).thenAnswer(invocation -> {

            AppUser user =
                    invocation.getArgument(
                            0
                    );

            user.setId(
                    generatedUserId
            );

            return user;
        });

        when(
                teamInvitationRepository.save(
                        any(TeamInvitation.class)
                )
        ).thenAnswer(invocation ->
                invocation.getArgument(
                        0
                )
        );
    }

    private AcceptTeamInvitationRequest
    createAcceptanceRequest(
            String token,
            String newPassword,
            String confirmNewPassword
    ) {
        return new AcceptTeamInvitationRequest(
                token,
                newPassword,
                confirmNewPassword
        );
    }

    private TeamInvitation createInvitation(
            Role invitedRole,
            AppUser invitedBy
    ) {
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
                invitedRole
        );

        invitation.setTokenHash(
                "a".repeat(
                        64
                )
        );

        invitation.setStatus(
                TeamInvitationStatus.PENDING
        );

        invitation.setInvitedByUser(
                invitedBy
        );

        invitation.setExpiresAt(
                LocalDateTime.now()
                        .plusHours(
                                72
                        )
        );

        invitation.setAcceptedAt(
                null
        );

        invitation.setDeclinedAt(
                null
        );

        invitation.setCancelledAt(
                null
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

    private AppUser createManager(
            Long id,
            String name,
            String email,
            Role role
    ) {
        AppUser manager =
                new AppUser();

        manager.setId(
                id
        );

        manager.setName(
                name
        );

        manager.setEmail(
                email
        );

        manager.setRole(
                role
        );

        manager.setStatus(
                UserStatus.ACTIVE
        );

        manager.setShop(
                shop
        );

        manager.setTokenVersion(
                0
        );

        manager.setFailedLoginAttempts(
                0
        );

        manager.setLockedUntil(
                null
        );

        return manager;
    }
}