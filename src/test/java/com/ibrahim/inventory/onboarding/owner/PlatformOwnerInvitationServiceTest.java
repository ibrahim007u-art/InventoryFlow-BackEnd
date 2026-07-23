package com.ibrahim.inventory.onboarding.owner;

import com.ibrahim.inventory.common.enums.OwnerInvitationStatus;
import com.ibrahim.inventory.common.enums.OwnerOnboardingRequestStatus;
import com.ibrahim.inventory.common.enums.Role;
import com.ibrahim.inventory.common.enums.ShopStatus;
import com.ibrahim.inventory.common.enums.UserStatus;
import com.ibrahim.inventory.email.EmailService;
import com.ibrahim.inventory.entity.Shop;
import com.ibrahim.inventory.exception.OwnerOnboardingException;
import com.ibrahim.inventory.exception.EmailSendException;
import static org.mockito.Mockito.doThrow;

import com.ibrahim.inventory.repository.ShopRepository;
import com.ibrahim.inventory.user.AppUser;
import com.ibrahim.inventory.user.AppUserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.AdditionalAnswers.returnsFirstArg;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class PlatformOwnerInvitationServiceTest {

    private OwnerInvitationRepository
            ownerInvitationRepository;

    private OwnerInvitationTokenService
            ownerInvitationTokenService;

    private OwnerInvitationExpiryService
            ownerInvitationExpiryService;

    private EmailService
            emailService;

    private AppUserRepository
            appUserRepository;

    private ShopRepository
            shopRepository;

    private PlatformOwnerInvitationService
            service;

    private OwnerOnboardingRequest
            approvedRequest;

    private Shop
            pendingShop;

    private AppUser
            pendingOwner;

    private AppUser
            platformAdmin;

    private OwnerInvitation
            invitation;

    @BeforeEach
    void setUp() {

        ownerInvitationRepository =
                mock(
                        OwnerInvitationRepository.class
                );

        ownerInvitationTokenService =
                mock(
                        OwnerInvitationTokenService.class
                );

        ownerInvitationExpiryService =
                mock(
                        OwnerInvitationExpiryService.class
                );

        emailService =
                mock(
                        EmailService.class
                );

        appUserRepository =
                mock(
                        AppUserRepository.class
                );

        shopRepository =
                mock(
                        ShopRepository.class
                );

        service =
                new PlatformOwnerInvitationService(
                        ownerInvitationRepository,
                        ownerInvitationTokenService,
                        ownerInvitationExpiryService,
                        emailService,
                        appUserRepository,
                        shopRepository
                );

        approvedRequest =
                createApprovedRequest();

        pendingShop =
                createPendingShop();

        pendingOwner =
                createPendingOwner(
                        pendingShop
                );

        platformAdmin =
                createPlatformAdmin();

        invitation =
                createInvitation(
                        approvedRequest,
                        pendingShop,
                        pendingOwner,
                        platformAdmin
                );

        when(
                appUserRepository.save(
                        any(AppUser.class)
                )
        ).thenAnswer(
                returnsFirstArg()
        );

        when(
                shopRepository.save(
                        any(Shop.class)
                )
        ).thenAnswer(
                returnsFirstArg()
        );
    }

    @Test
    void acceptedInvitationShouldActivateOwnerAndShop() {

        invitation.setStatus(
                OwnerInvitationStatus.ACCEPTED
        );

        arrangeInvitationLookup(
                invitation
        );

        var response =
                service.activateOwnerAndShop(
                        30L
                );

        assertNotNull(
                response
        );

        assertEquals(
                UserStatus.ACTIVE,
                pendingOwner.getStatus()
        );

        assertEquals(
                ShopStatus.TRIAL,
                pendingShop.getStatus()
        );

        assertEquals(
                0,
                pendingOwner.getFailedLoginAttempts()
        );

        assertNull(
                pendingOwner.getLockedUntil()
        );

        assertNull(
                pendingOwner.getLastLoginAt()
        );

        verify(
                appUserRepository
        ).save(
                pendingOwner
        );

        verify(
                shopRepository
        ).save(
                pendingShop
        );
        verify(
                emailService
        ).sendOwnerActivatedEmail(
                "owner@example.com",
                "Ibrahim",
                "JavaShop",
                ShopStatus.TRIAL
        );
    }

    @Test
    void activationEmailFailureShouldNotRollbackOwnerAndShop() {

        invitation.setStatus(
                OwnerInvitationStatus.ACCEPTED
        );

        arrangeInvitationLookup(
                invitation
        );

        doThrow(
                new EmailSendException(
                        "SMTP unavailable"
                )
        ).when(
                emailService
        ).sendOwnerActivatedEmail(
                "owner@example.com",
                "Ibrahim",
                "JavaShop",
                ShopStatus.TRIAL
        );

        var response =
                service.activateOwnerAndShop(
                        30L
                );

        assertNotNull(
                response
        );

        assertEquals(
                UserStatus.ACTIVE,
                pendingOwner.getStatus()
        );

        assertEquals(
                ShopStatus.TRIAL,
                pendingShop.getStatus()
        );

        verify(
                appUserRepository
        ).save(
                pendingOwner
        );

        verify(
                shopRepository
        ).save(
                pendingShop
        );

        verify(
                emailService
        ).sendOwnerActivatedEmail(
                "owner@example.com",
                "Ibrahim",
                "JavaShop",
                ShopStatus.TRIAL
        );
    }

    @Test
    void pendingInvitationShouldNotBeActivated() {

        invitation.setStatus(
                OwnerInvitationStatus.PENDING
        );

        arrangeInvitationLookup(
                invitation
        );

        OwnerOnboardingException exception =
                assertThrows(
                        OwnerOnboardingException.class,
                        () ->
                                service.activateOwnerAndShop(
                                        30L
                                )
                );

        assertEquals(
                "Owner invitation must be accepted before activation",
                exception.getMessage()
        );

        verify(
                appUserRepository,
                never()
        ).save(
                any(AppUser.class)
        );

        verify(
                shopRepository,
                never()
        ).save(
                any(Shop.class)
        );
    }

    @Test
    void nonApprovedOnboardingRequestShouldBlockActivation() {

        approvedRequest.setStatus(
                OwnerOnboardingRequestStatus.PENDING
        );

        invitation.setStatus(
                OwnerInvitationStatus.ACCEPTED
        );

        arrangeInvitationLookup(
                invitation
        );

        OwnerOnboardingException exception =
                assertThrows(
                        OwnerOnboardingException.class,
                        () ->
                                service.activateOwnerAndShop(
                                        30L
                                )
                );

        assertEquals(
                "Onboarding request must be approved before activation",
                exception.getMessage()
        );

        verify(
                appUserRepository,
                never()
        ).save(
                any(AppUser.class)
        );
    }

    @Test
    void invalidOwnerRoleShouldBlockActivation() {

        invitation.setStatus(
                OwnerInvitationStatus.ACCEPTED
        );

        pendingOwner.setRole(
                Role.ADMIN
        );

        arrangeInvitationLookup(
                invitation
        );

        OwnerOnboardingException exception =
                assertThrows(
                        OwnerOnboardingException.class,
                        () ->
                                service.activateOwnerAndShop(
                                        30L
                                )
                );

        assertEquals(
                "Invitation is not assigned to a valid OWNER account",
                exception.getMessage()
        );

        verify(
                appUserRepository,
                never()
        ).save(
                any(AppUser.class)
        );
    }

    @Test
    void activeOwnerShouldBlockRepeatedActivation() {

        invitation.setStatus(
                OwnerInvitationStatus.ACCEPTED
        );

        pendingOwner.setStatus(
                UserStatus.ACTIVE
        );

        arrangeInvitationLookup(
                invitation
        );

        OwnerOnboardingException exception =
                assertThrows(
                        OwnerOnboardingException.class,
                        () ->
                                service.activateOwnerAndShop(
                                        30L
                                )
                );

        assertEquals(
                "OWNER account is not waiting for activation",
                exception.getMessage()
        );

        verify(
                appUserRepository,
                never()
        ).save(
                any(AppUser.class)
        );
    }

    @Test
    void nonPendingShopShouldBlockActivation() {

        invitation.setStatus(
                OwnerInvitationStatus.ACCEPTED
        );

        pendingShop.setStatus(
                ShopStatus.TRIAL
        );

        arrangeInvitationLookup(
                invitation
        );

        OwnerOnboardingException exception =
                assertThrows(
                        OwnerOnboardingException.class,
                        () ->
                                service.activateOwnerAndShop(
                                        30L
                                )
                );

        assertEquals(
                "Shop is not waiting for activation",
                exception.getMessage()
        );

        verify(
                shopRepository,
                never()
        ).save(
                any(Shop.class)
        );
    }

    @Test
    void ownerAndShopMismatchShouldBlockActivation() {

        invitation.setStatus(
                OwnerInvitationStatus.ACCEPTED
        );

        Shop otherShop =
                new Shop();

        otherShop.setId(
                99L
        );

        otherShop.setName(
                "Other Shop"
        );

        otherShop.setStatus(
                ShopStatus.PENDING_ACTIVATION
        );

        pendingOwner.setShop(
                otherShop
        );

        arrangeInvitationLookup(
                invitation
        );

        OwnerOnboardingException exception =
                assertThrows(
                        OwnerOnboardingException.class,
                        () ->
                                service.activateOwnerAndShop(
                                        30L
                                )
                );

        assertEquals(
                "OWNER and Shop relationship is invalid",
                exception.getMessage()
        );

        verify(
                appUserRepository,
                never()
        ).save(
                any(AppUser.class)
        );

        verify(
                shopRepository,
                never()
        ).save(
                any(Shop.class)
        );
    }

    @Test
    void pendingInvitationShouldBeResentWithRotatedToken() {

        LocalDateTime newExpiresAt =
                LocalDateTime.now()
                        .plusHours(24);

        OwnerInvitationTokenService
                .GeneratedInvitationToken generatedToken =
                new OwnerInvitationTokenService
                        .GeneratedInvitationToken(
                        "new-raw-owner-token",
                        "b".repeat(64),
                        newExpiresAt
                );

        invitation.setStatus(
                OwnerInvitationStatus.PENDING
        );

        arrangeInvitationLookup(
                invitation
        );

        when(
                ownerInvitationTokenService
                        .generateToken()
        ).thenReturn(
                generatedToken
        );

        when(
                ownerInvitationTokenService
                        .getExpirationHours()
        ).thenReturn(
                24L
        );

        var response =
                service.resendInvitation(
                        30L
                );

        assertNotNull(
                response
        );

        assertEquals(
                OwnerInvitationStatus.PENDING,
                invitation.getStatus()
        );

        assertEquals(
                "b".repeat(64),
                invitation.getTokenHash()
        );

        assertEquals(
                newExpiresAt,
                invitation.getExpiresAt()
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

        verify(
                ownerInvitationRepository
        ).save(
                invitation
        );

        verify(
                emailService
        ).sendOwnerInvitationEmail(
                "owner@example.com",
                "Ibrahim",
                "JavaShop",
                "new-raw-owner-token",
                24L
        );
    }

    @Test
    void acceptedInvitationShouldNotBeResent() {

        invitation.setStatus(
                OwnerInvitationStatus.ACCEPTED
        );

        arrangeInvitationLookup(
                invitation
        );

        OwnerOnboardingException exception =
                assertThrows(
                        OwnerOnboardingException.class,
                        () ->
                                service.resendInvitation(
                                        30L
                                )
                );

        assertEquals(
                "Only pending or expired owner invitations can be resent",
                exception.getMessage()
        );

        verify(
                ownerInvitationTokenService,
                never()
        ).generateToken();

        verify(
                emailService,
                never()
        ).sendOwnerInvitationEmail(
                any(),
                any(),
                any(),
                any(),
                org.mockito.ArgumentMatchers.anyLong()
        );
    }

    @Test
    void pendingInvitationShouldBeCancelled() {

        invitation.setStatus(
                OwnerInvitationStatus.PENDING
        );

        arrangeInvitationLookup(
                invitation
        );

        var response =
                service.cancelInvitation(
                        30L
                );

        assertNotNull(
                response
        );

        assertEquals(
                OwnerInvitationStatus.CANCELLED,
                invitation.getStatus()
        );

        assertNotNull(
                invitation.getCancelledAt()
        );

        assertNull(
                invitation.getAcceptedAt()
        );

        assertNull(
                invitation.getDeclinedAt()
        );

        verify(
                ownerInvitationRepository
        ).save(
                invitation
        );
    }

    @Test
    void acceptedInvitationShouldNotBeCancelled() {

        invitation.setStatus(
                OwnerInvitationStatus.ACCEPTED
        );

        arrangeInvitationLookup(
                invitation
        );

        OwnerOnboardingException exception =
                assertThrows(
                        OwnerOnboardingException.class,
                        () ->
                                service.cancelInvitation(
                                        30L
                                )
                );

        assertEquals(
                "Only pending owner invitations can be cancelled",
                exception.getMessage()
        );

        verify(
                ownerInvitationRepository,
                never()
        ).save(
                any(OwnerInvitation.class)
        );
    }

    @Test
    void nullInvitationIdShouldBeRejected() {

        OwnerOnboardingException exception =
                assertThrows(
                        OwnerOnboardingException.class,
                        () ->
                                service.activateOwnerAndShop(
                                        null
                                )
                );

        assertEquals(
                "Owner invitation ID is required",
                exception.getMessage()
        );

        verify(
                ownerInvitationRepository,
                never()
        ).findWithRelationsById(
                any()
        );
    }

    @Test
    void unknownInvitationShouldBeRejected() {

        when(
                ownerInvitationRepository
                        .findWithRelationsById(
                                999L
                        )
        ).thenReturn(
                Optional.empty()
        );

        OwnerOnboardingException exception =
                assertThrows(
                        OwnerOnboardingException.class,
                        () ->
                                service.activateOwnerAndShop(
                                        999L
                                )
                );

        assertEquals(
                "Owner invitation not found",
                exception.getMessage()
        );
    }

    private void arrangeInvitationLookup(
            OwnerInvitation invitationToReturn
    ) {
        when(
                ownerInvitationRepository
                        .findWithRelationsById(
                                30L
                        )
        ).thenReturn(
                Optional.of(
                        invitationToReturn
                )
        );
    }

    private OwnerOnboardingRequest
    createApprovedRequest() {

        OwnerOnboardingRequest request =
                new OwnerOnboardingRequest();

        request.setId(
                100L
        );

        request.setRequestReference(
                "IF-REQ-ABC123"
        );

        request.setShopName(
                "JavaShop"
        );

        request.setOwnerName(
                "Ibrahim"
        );

        request.setOwnerEmail(
                "owner@example.com"
        );

        request.setStatus(
                OwnerOnboardingRequestStatus.APPROVED
        );

        return request;
    }

    private Shop createPendingShop() {

        Shop shop =
                new Shop();

        shop.setId(
                10L
        );

        shop.setName(
                "JavaShop"
        );

        shop.setStatus(
                ShopStatus.PENDING_ACTIVATION
        );

        return shop;
    }

    private AppUser createPendingOwner(
            Shop ownerShop
    ) {
        AppUser owner =
                new AppUser();

        owner.setId(
                20L
        );

        owner.setName(
                "Ibrahim"
        );

        owner.setEmail(
                "owner@example.com"
        );

        owner.setPassword(
                "$2a$owner-password"
        );

        owner.setRole(
                Role.OWNER
        );

        owner.setStatus(
                UserStatus.PENDING_ACTIVATION
        );

        owner.setShop(
                ownerShop
        );

        owner.setTokenVersion(
                1
        );

        owner.setFailedLoginAttempts(
                0
        );

        owner.setLockedUntil(
                null
        );

        owner.setPasswordChangedAt(
                LocalDateTime.now()
        );

        owner.setLastLoginAt(
                null
        );

        return owner;
    }

    private AppUser createPlatformAdmin() {

        AppUser admin =
                new AppUser();

        admin.setId(
                1L
        );

        admin.setName(
                "Platform Admin"
        );

        admin.setEmail(
                "platform@example.com"
        );

        admin.setPassword(
                "$2a$platform-password"
        );

        admin.setRole(
                Role.PLATFORM_ADMIN
        );

        admin.setStatus(
                UserStatus.ACTIVE
        );

        admin.setShop(
                null
        );

        return admin;
    }

    private OwnerInvitation createInvitation(
            OwnerOnboardingRequest request,
            Shop shop,
            AppUser owner,
            AppUser creator
    ) {
        OwnerInvitation invitation =
                new OwnerInvitation();

        invitation.setId(
                30L
        );

        invitation.setOnboardingRequest(
                request
        );

        invitation.setShop(
                shop
        );

        invitation.setOwnerUser(
                owner
        );

        invitation.setInvitedEmail(
                owner.getEmail()
        );

        invitation.setTokenHash(
                "a".repeat(64)
        );

        invitation.setStatus(
                OwnerInvitationStatus.PENDING
        );

        invitation.setExpiresAt(
                LocalDateTime.now()
                        .plusHours(24)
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

        invitation.setCreatedByUser(
                creator
        );

        return invitation;
    }
}