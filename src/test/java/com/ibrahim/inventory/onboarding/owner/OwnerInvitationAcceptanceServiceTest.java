package com.ibrahim.inventory.onboarding.owner;

import com.ibrahim.inventory.common.enums.OwnerInvitationStatus;
import com.ibrahim.inventory.common.enums.Role;
import com.ibrahim.inventory.common.enums.ShopStatus;
import com.ibrahim.inventory.common.enums.UserStatus;
import com.ibrahim.inventory.entity.Shop;
import com.ibrahim.inventory.exception.OwnerOnboardingException;
import com.ibrahim.inventory.onboarding.owner.dto.AcceptOwnerInvitationRequest;
import com.ibrahim.inventory.onboarding.owner.dto.OwnerInvitationAcceptedResponse;
import com.ibrahim.inventory.onboarding.owner.dto.OwnerInvitationValidationResponse;
import com.ibrahim.inventory.user.AppUser;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class OwnerInvitationAcceptanceServiceTest {

    private OwnerInvitationRepository
            ownerInvitationRepository;

    private OwnerInvitationTokenService
            ownerInvitationTokenService;

    private PasswordEncoder
            passwordEncoder;

    private OwnerInvitationExpiryService
            ownerInvitationExpiryService;

    private OwnerInvitationAcceptanceService
            service;

    private Shop shop;

    private AppUser owner;

    private OwnerInvitation invitation;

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

        passwordEncoder =
                mock(
                        PasswordEncoder.class
                );

        ownerInvitationExpiryService =
                mock(
                        OwnerInvitationExpiryService.class
                );

        service =
                new OwnerInvitationAcceptanceService(
                        ownerInvitationRepository,
                        ownerInvitationTokenService,
                        passwordEncoder,
                        ownerInvitationExpiryService
                );

        shop =
                createPendingShop();

        owner =
                createPendingOwner(
                        shop
                );

        invitation =
                createPendingInvitation(
                        owner,
                        shop
                );
    }

    @Test
    void validInvitationValidationShouldReturnOwnerAndShopDetails() {

        arrangeInvitationLookup(
                "raw-owner-token",
                invitation
        );

        OwnerInvitationValidationResponse response =
                service.validateInvitation(
                        "raw-owner-token"
                );

        assertEquals(
                true,
                response.valid()
        );

        assertEquals(
                "Ibrahim",
                response.ownerName()
        );

        assertEquals(
                "owner@example.com",
                response.ownerEmail()
        );

        assertEquals(
                "JavaShop",
                response.shopName()
        );

        assertEquals(
                invitation.getExpiresAt(),
                response.expiresAt()
        );

        assertEquals(
                "Owner invitation is valid.",
                response.message()
        );
    }

    @Test
    void validAcceptanceShouldSetOwnerPasswordAndConsumeInvitation() {

        arrangeInvitationLookup(
                "raw-owner-token",
                invitation
        );

        AcceptOwnerInvitationRequest request =
                createAcceptanceRequest(
                        "Strong@123",
                        "Strong@123"
                );

        when(
                passwordEncoder.matches(
                        "Strong@123",
                        "$2a$bootstrap-password"
                )
        ).thenReturn(false);

        when(
                passwordEncoder.encode(
                        "Strong@123"
                )
        ).thenReturn(
                "$2a$new-owner-password"
        );

        when(
                ownerInvitationRepository.save(
                        any(OwnerInvitation.class)
                )
        ).thenAnswer(invocation ->
                invocation.getArgument(0)
        );

        OwnerInvitationAcceptedResponse response =
                service.acceptInvitation(
                        request
                );

        assertEquals(
                "Ibrahim",
                response.ownerName()
        );

        assertEquals(
                "owner@example.com",
                response.ownerEmail()
        );

        assertEquals(
                "JavaShop",
                response.shopName()
        );

        assertEquals(
                OwnerInvitationStatus.ACCEPTED,
                response.invitationStatus()
        );

        assertEquals(
                UserStatus.PENDING_ACTIVATION,
                response.ownerStatus()
        );

        assertEquals(
                ShopStatus.PENDING_ACTIVATION,
                response.shopStatus()
        );

        assertNotNull(
                response.acceptedAt()
        );

        assertEquals(
                "$2a$new-owner-password",
                owner.getPassword()
        );

        assertNotNull(
                owner.getPasswordChangedAt()
        );

        assertEquals(
                1,
                owner.getTokenVersion()
        );

        assertEquals(
                0,
                owner.getFailedLoginAttempts()
        );

        assertNull(
                owner.getLockedUntil()
        );

        assertNull(
                owner.getLastLoginAt()
        );

        assertEquals(
                UserStatus.PENDING_ACTIVATION,
                owner.getStatus()
        );

        assertEquals(
                ShopStatus.PENDING_ACTIVATION,
                shop.getStatus()
        );

        assertEquals(
                OwnerInvitationStatus.ACCEPTED,
                invitation.getStatus()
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
                ownerInvitationRepository
        ).save(
                invitation
        );
    }

    @Test
    void passwordMismatchShouldBeRejected() {

        arrangeInvitationLookup(
                "raw-owner-token",
                invitation
        );

        AcceptOwnerInvitationRequest request =
                createAcceptanceRequest(
                        "Strong@123",
                        "Different@123"
                );

        OwnerOnboardingException exception =
                assertThrows(
                        OwnerOnboardingException.class,
                        () ->
                                service.acceptInvitation(
                                        request
                                )
                );

        assertEquals(
                "New password and confirm password do not match",
                exception.getMessage()
        );

        verify(
                passwordEncoder,
                never()
        ).encode(
                any()
        );

        verify(
                ownerInvitationRepository,
                never()
        ).save(
                any(OwnerInvitation.class)
        );
    }

    @Test
    void bootstrapPasswordReuseShouldBeRejected() {

        arrangeInvitationLookup(
                "raw-owner-token",
                invitation
        );

        AcceptOwnerInvitationRequest request =
                createAcceptanceRequest(
                        "Strong@123",
                        "Strong@123"
                );

        when(
                passwordEncoder.matches(
                        "Strong@123",
                        "$2a$bootstrap-password"
                )
        ).thenReturn(true);

        OwnerOnboardingException exception =
                assertThrows(
                        OwnerOnboardingException.class,
                        () ->
                                service.acceptInvitation(
                                        request
                                )
                );

        assertEquals(
                "New password must be different from the current password",
                exception.getMessage()
        );

        verify(
                passwordEncoder,
                never()
        ).encode(
                any()
        );

        verify(
                ownerInvitationRepository,
                never()
        ).save(
                any(OwnerInvitation.class)
        );
    }

    @Test
    void alreadyAcceptedInvitationShouldBeRejected() {

        invitation.setStatus(
                OwnerInvitationStatus.ACCEPTED
        );

        arrangeInvitationLookup(
                "used-owner-token",
                invitation
        );

        AcceptOwnerInvitationRequest request =
                createAcceptanceRequest(
                        "Strong@123",
                        "Strong@123"
                );
        request.setToken(
                "used-owner-token"
        );

        OwnerOnboardingException exception =
                assertThrows(
                        OwnerOnboardingException.class,
                        () ->
                                service.acceptInvitation(
                                        request
                                )
                );

        assertEquals(
                "Owner invitation has already been used or is no longer available",
                exception.getMessage()
        );

        verify(
                passwordEncoder,
                never()
        ).encode(
                any()
        );
    }

    @Test
    void expiredPendingInvitationShouldBeMarkedExpiredAndRejected() {

        invitation.setExpiresAt(
                LocalDateTime.now()
                        .minusMinutes(5)
        );

        arrangeInvitationLookup(
                "expired-owner-token",
                invitation
        );

        AcceptOwnerInvitationRequest request =
                createAcceptanceRequest(
                        "Strong@123",
                        "Strong@123"
                );
        request.setToken(
                "expired-owner-token"
        );

        OwnerOnboardingException exception =
                assertThrows(
                        OwnerOnboardingException.class,
                        () ->
                                service.acceptInvitation(
                                        request
                                )
                );

        assertEquals(
                "Invalid or expired owner invitation",
                exception.getMessage()
        );

        verify(
                ownerInvitationExpiryService
        ).markExpired(
                30L
        );

        verify(
                passwordEncoder,
                never()
        ).encode(
                any()
        );
    }

    @Test
    void invalidOwnerRoleShouldBeRejected() {

        owner.setRole(
                Role.ADMIN
        );

        arrangeInvitationLookup(
                "invalid-role-token",
                invitation
        );

        AcceptOwnerInvitationRequest request =
                createAcceptanceRequest(
                        "Strong@123",
                        "Strong@123"
                );
        request.setToken(
                "invalid-role-token"
        );

        OwnerOnboardingException exception =
                assertThrows(
                        OwnerOnboardingException.class,
                        () ->
                                service.acceptInvitation(
                                        request
                                )
                );

        assertEquals(
                "Invitation is not assigned to an OWNER account",
                exception.getMessage()
        );

        verify(
                passwordEncoder,
                never()
        ).encode(
                any()
        );
    }

    @Test
    void activeOwnerShouldBeRejected() {

        owner.setStatus(
                UserStatus.ACTIVE
        );

        arrangeInvitationLookup(
                "active-owner-token",
                invitation
        );

        AcceptOwnerInvitationRequest request =
                createAcceptanceRequest(
                        "Strong@123",
                        "Strong@123"
                );
        request.setToken(
                "active-owner-token"
        );

        OwnerOnboardingException exception =
                assertThrows(
                        OwnerOnboardingException.class,
                        () ->
                                service.acceptInvitation(
                                        request
                                )
                );

        assertEquals(
                "Owner account is not waiting for activation",
                exception.getMessage()
        );
    }

    @Test
    void activeShopShouldBeRejected() {

        shop.setStatus(
                ShopStatus.ACTIVE
        );

        arrangeInvitationLookup(
                "active-shop-token",
                invitation
        );

        AcceptOwnerInvitationRequest request =
                createAcceptanceRequest(
                        "Strong@123",
                        "Strong@123"
                );
        request.setToken(
                "active-shop-token"
        );

        OwnerOnboardingException exception =
                assertThrows(
                        OwnerOnboardingException.class,
                        () ->
                                service.acceptInvitation(
                                        request
                                )
                );

        assertEquals(
                "Shop is not waiting for activation",
                exception.getMessage()
        );
    }

    @Test
    void ownerAndInvitationShopMismatchShouldBeRejected() {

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

        owner.setShop(
                otherShop
        );

        arrangeInvitationLookup(
                "cross-shop-token",
                invitation
        );

        AcceptOwnerInvitationRequest request =
                createAcceptanceRequest(
                        "Strong@123",
                        "Strong@123"
                );
        request.setToken(
                "cross-shop-token"
        );

        OwnerOnboardingException exception =
                assertThrows(
                        OwnerOnboardingException.class,
                        () ->
                                service.acceptInvitation(
                                        request
                                )
                );

        assertEquals(
                "Owner and Shop invitation relationship is invalid",
                exception.getMessage()
        );

        verify(
                passwordEncoder,
                never()
        ).encode(
                any()
        );
    }

    @Test
    void blankTokenShouldBeRejected() {

        AcceptOwnerInvitationRequest request =
                createAcceptanceRequest(
                        "Strong@123",
                        "Strong@123"
                );

        request.setToken(
                "   "
        );

        OwnerOnboardingException exception =
                assertThrows(
                        OwnerOnboardingException.class,
                        () ->
                                service.acceptInvitation(
                                        request
                                )
                );

        assertEquals(
                "Invalid or expired owner invitation",
                exception.getMessage()
        );

        verify(
                ownerInvitationTokenService,
                never()
        ).hashToken(
                any()
        );
    }

    private void arrangeInvitationLookup(
            String rawToken,
            OwnerInvitation invitationToReturn
    ) {
        when(
                ownerInvitationTokenService
                        .hashToken(
                                rawToken
                        )
        ).thenReturn(
                "a".repeat(64)
        );

        when(
                ownerInvitationRepository
                        .findWithRelationsByTokenHash(
                                "a".repeat(64)
                        )
        ).thenReturn(
                Optional.of(
                        invitationToReturn
                )
        );
    }

    private AcceptOwnerInvitationRequest
    createAcceptanceRequest(
            String newPassword,
            String confirmNewPassword
    ) {
        AcceptOwnerInvitationRequest request =
                new AcceptOwnerInvitationRequest();

        request.setToken(
                "raw-owner-token"
        );

        request.setNewPassword(
                newPassword
        );

        request.setConfirmNewPassword(
                confirmNewPassword
        );

        return request;
    }

    private Shop createPendingShop() {

        Shop createdShop =
                new Shop();

        createdShop.setId(
                10L
        );

        createdShop.setName(
                "JavaShop"
        );

        createdShop.setStatus(
                ShopStatus.PENDING_ACTIVATION
        );

        return createdShop;
    }

    private AppUser createPendingOwner(
            Shop ownerShop
    ) {
        AppUser createdOwner =
                new AppUser();

        createdOwner.setId(
                20L
        );

        createdOwner.setName(
                "Ibrahim"
        );

        createdOwner.setEmail(
                "owner@example.com"
        );

        createdOwner.setPassword(
                "$2a$bootstrap-password"
        );

        createdOwner.setRole(
                Role.OWNER
        );

        createdOwner.setStatus(
                UserStatus.PENDING_ACTIVATION
        );

        createdOwner.setShop(
                ownerShop
        );

        createdOwner.setTokenVersion(
                0
        );

        createdOwner.setFailedLoginAttempts(
                0
        );

        createdOwner.setLockedUntil(
                null
        );

        createdOwner.setPasswordChangedAt(
                null
        );

        createdOwner.setLastLoginAt(
                null
        );

        return createdOwner;
    }

    private OwnerInvitation createPendingInvitation(
            AppUser invitationOwner,
            Shop invitationShop
    ) {
        OwnerInvitation createdInvitation =
                new OwnerInvitation();

        createdInvitation.setId(
                30L
        );

        createdInvitation.setShop(
                invitationShop
        );

        createdInvitation.setOwnerUser(
                invitationOwner
        );

        createdInvitation.setInvitedEmail(
                invitationOwner.getEmail()
        );

        createdInvitation.setTokenHash(
                "a".repeat(64)
        );

        createdInvitation.setStatus(
                OwnerInvitationStatus.PENDING
        );

        createdInvitation.setExpiresAt(
                LocalDateTime.now()
                        .plusHours(24)
        );

        createdInvitation.setAcceptedAt(
                null
        );

        createdInvitation.setDeclinedAt(
                null
        );

        createdInvitation.setCancelledAt(
                null
        );

        return createdInvitation;
    }
}