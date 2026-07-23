package com.ibrahim.inventory.onboarding.owner;

import com.ibrahim.inventory.common.enums.OwnerInvitationStatus;
import com.ibrahim.inventory.common.enums.OwnerOnboardingRequestStatus;
import com.ibrahim.inventory.common.enums.RegistrationSource;
import com.ibrahim.inventory.common.enums.Role;
import com.ibrahim.inventory.common.enums.ShopStatus;
import com.ibrahim.inventory.common.enums.UserStatus;
import com.ibrahim.inventory.email.EmailService;
import com.ibrahim.inventory.entity.Shop;
import com.ibrahim.inventory.exception.EmailSendException;
import com.ibrahim.inventory.exception.OwnerOnboardingException;
import com.ibrahim.inventory.onboarding.owner.dto.OwnerOnboardingApprovalResponse;
import com.ibrahim.inventory.repository.ShopRepository;
import com.ibrahim.inventory.user.AppUser;
import com.ibrahim.inventory.user.AppUserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class PlatformOwnerOnboardingServiceTest {

    private OwnerOnboardingRequestRepository
            ownerOnboardingRequestRepository;

    private OwnerInvitationRepository
            ownerInvitationRepository;

    private ShopRepository
            shopRepository;

    private AppUserRepository
            appUserRepository;

    private OwnerInvitationTokenService
            ownerInvitationTokenService;

    private PasswordEncoder
            passwordEncoder;

    private EmailService
            emailService;

    private PlatformOwnerOnboardingService
            service;

    private OwnerOnboardingRequest
            pendingRequest;

    private AppUser
            platformAdmin;

    @BeforeEach
    void setUp() {

        ownerOnboardingRequestRepository =
                mock(
                        OwnerOnboardingRequestRepository.class
                );

        ownerInvitationRepository =
                mock(
                        OwnerInvitationRepository.class
                );

        shopRepository =
                mock(
                        ShopRepository.class
                );

        appUserRepository =
                mock(
                        AppUserRepository.class
                );

        ownerInvitationTokenService =
                mock(
                        OwnerInvitationTokenService.class
                );

        passwordEncoder =
                mock(
                        PasswordEncoder.class
                );

        emailService =
                mock(
                        EmailService.class
                );

        service =
                new PlatformOwnerOnboardingService(
                        ownerOnboardingRequestRepository,
                        ownerInvitationRepository,
                        shopRepository,
                        appUserRepository,
                        ownerInvitationTokenService,
                        passwordEncoder,
                        emailService
                );

        pendingRequest =
                createPendingRequest();

        platformAdmin =
                createPlatformAdmin();
    }

    @Test
    void validApprovalShouldCreatePendingShopOwnerAndInvitation() {

        LocalDateTime invitationExpiresAt =
                LocalDateTime.now()
                        .plusHours(24);

        OwnerInvitationTokenService
                .GeneratedInvitationToken generatedToken =
                new OwnerInvitationTokenService
                        .GeneratedInvitationToken(
                        "raw-owner-token",
                        "a".repeat(64),
                        invitationExpiresAt
                );

        arrangeRequestAndPlatformAdmin();

        when(
                ownerInvitationRepository
                        .existsByOnboardingRequest_Id(
                                100L
                        )
        ).thenReturn(false);

        when(
                appUserRepository.existsByEmail(
                        "owner@example.com"
                )
        ).thenReturn(false);

        when(
                shopRepository.existsByNameIgnoreCase(
                        "JavaShop"
                )
        ).thenReturn(false);

        when(
                ownerInvitationRepository
                        .existsByInvitedEmailIgnoreCaseAndStatus(
                                "owner@example.com",
                                OwnerInvitationStatus.PENDING
                        )
        ).thenReturn(false);

        when(
                shopRepository.save(
                        any(Shop.class)
                )
        ).thenAnswer(invocation -> {

            Shop shop =
                    invocation.getArgument(0);

            shop.setId(10L);

            return shop;
        });

        when(
                passwordEncoder.encode(
                        anyString()
                )
        ).thenReturn(
                "$2a$encoded-bootstrap-password"
        );

        when(
                appUserRepository.save(
                        any(AppUser.class)
                )
        ).thenAnswer(invocation -> {

            AppUser user =
                    invocation.getArgument(0);

            user.setId(20L);

            return user;
        });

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

        when(
                ownerInvitationRepository.save(
                        any(OwnerInvitation.class)
                )
        ).thenAnswer(invocation -> {

            OwnerInvitation invitation =
                    invocation.getArgument(0);

            invitation.setId(30L);

            return invitation;
        });

        when(
                ownerOnboardingRequestRepository.save(
                        any(OwnerOnboardingRequest.class)
                )
        ).thenAnswer(invocation ->
                invocation.getArgument(0)
        );

        OwnerOnboardingApprovalResponse response =
                service.approveRequest(
                        100L,
                        " PLATFORM@EXAMPLE.COM "
                );

        assertEquals(
                100L,
                response.requestId()
        );

        assertEquals(
                "IF-REQ-ABC123",
                response.requestReference()
        );

        assertEquals(
                OwnerOnboardingRequestStatus.APPROVED,
                response.requestStatus()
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
                ShopStatus.PENDING_ACTIVATION,
                response.shopStatus()
        );

        assertEquals(
                20L,
                response.ownerUserId()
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
                UserStatus.PENDING_ACTIVATION,
                response.ownerStatus()
        );

        assertEquals(
                30L,
                response.invitationId()
        );

        assertEquals(
                OwnerInvitationStatus.PENDING,
                response.invitationStatus()
        );

        assertEquals(
                invitationExpiresAt,
                response.invitationExpiresAt()
        );

        ArgumentCaptor<Shop> shopCaptor =
                ArgumentCaptor.forClass(
                        Shop.class
                );

        verify(
                shopRepository
        ).save(
                shopCaptor.capture()
        );

        Shop savedShop =
                shopCaptor.getValue();

        assertEquals(
                "JavaShop",
                savedShop.getName()
        );

        assertEquals(
                ShopStatus.PENDING_ACTIVATION,
                savedShop.getStatus()
        );

        ArgumentCaptor<AppUser> ownerCaptor =
                ArgumentCaptor.forClass(
                        AppUser.class
                );

        verify(
                appUserRepository
        ).save(
                ownerCaptor.capture()
        );

        AppUser savedOwner =
                ownerCaptor.getValue();

        assertEquals(
                "Ibrahim",
                savedOwner.getName()
        );

        assertEquals(
                "owner@example.com",
                savedOwner.getEmail()
        );

        assertEquals(
                "$2a$encoded-bootstrap-password",
                savedOwner.getPassword()
        );

        assertEquals(
                Role.OWNER,
                savedOwner.getRole()
        );

        assertEquals(
                UserStatus.PENDING_ACTIVATION,
                savedOwner.getStatus()
        );

        assertEquals(
                savedShop,
                savedOwner.getShop()
        );

        assertEquals(
                0,
                savedOwner.getTokenVersion()
        );

        assertEquals(
                0,
                savedOwner.getFailedLoginAttempts()
        );

        assertNull(
                savedOwner.getLockedUntil()
        );

        assertNull(
                savedOwner.getPasswordChangedAt()
        );

        assertNull(
                savedOwner.getLastLoginAt()
        );

        ArgumentCaptor<OwnerInvitation>
                invitationCaptor =
                ArgumentCaptor.forClass(
                        OwnerInvitation.class
                );

        verify(
                ownerInvitationRepository
        ).save(
                invitationCaptor.capture()
        );

        OwnerInvitation savedInvitation =
                invitationCaptor.getValue();

        assertEquals(
                pendingRequest,
                savedInvitation
                        .getOnboardingRequest()
        );

        assertEquals(
                savedShop,
                savedInvitation.getShop()
        );

        assertEquals(
                savedOwner,
                savedInvitation.getOwnerUser()
        );

        assertEquals(
                "owner@example.com",
                savedInvitation.getInvitedEmail()
        );

        assertEquals(
                "a".repeat(64),
                savedInvitation.getTokenHash()
        );

        assertEquals(
                OwnerInvitationStatus.PENDING,
                savedInvitation.getStatus()
        );

        assertEquals(
                invitationExpiresAt,
                savedInvitation.getExpiresAt()
        );

        assertEquals(
                platformAdmin,
                savedInvitation.getCreatedByUser()
        );

        assertNull(
                savedInvitation.getAcceptedAt()
        );

        assertNull(
                savedInvitation.getDeclinedAt()
        );

        assertNull(
                savedInvitation.getCancelledAt()
        );

        assertEquals(
                OwnerOnboardingRequestStatus.APPROVED,
                pendingRequest.getStatus()
        );

        assertEquals(
                platformAdmin,
                pendingRequest.getReviewedByUser()
        );

        assertNotNull(
                pendingRequest.getReviewedAt()
        );

        assertNull(
                pendingRequest.getRejectionReason()
        );

        verify(
                emailService
        ).sendOwnerInvitationEmail(
                "owner@example.com",
                "Ibrahim",
                "JavaShop",
                "raw-owner-token",
                24L
        );
    }

    @Test
    void nonPlatformAdminReviewerShouldBeRejected() {

        AppUser ownerReviewer =
                createPlatformAdmin();

        ownerReviewer.setRole(
                Role.OWNER
        );

        when(
                ownerOnboardingRequestRepository
                        .findWithReviewerById(
                                100L
                        )
        ).thenReturn(
                Optional.of(
                        pendingRequest
                )
        );

        when(
                appUserRepository.findByEmail(
                        "owner-reviewer@example.com"
                )
        ).thenReturn(
                Optional.of(
                        ownerReviewer
                )
        );

        OwnerOnboardingException exception =
                assertThrows(
                        OwnerOnboardingException.class,
                        () ->
                                service.approveRequest(
                                        100L,
                                        "owner-reviewer@example.com"
                                )
                );

        assertEquals(
                "Only PLATFORM_ADMIN can review owner onboarding requests",
                exception.getMessage()
        );

        verify(
                shopRepository,
                never()
        ).save(
                any(Shop.class)
        );

        verify(
                appUserRepository,
                never()
        ).save(
                any(AppUser.class)
        );
    }

    @Test
    void inactivePlatformAdminShouldBeRejected() {

        platformAdmin.setStatus(
                UserStatus.INACTIVE
        );

        arrangeRequestAndPlatformAdmin();

        OwnerOnboardingException exception =
                assertThrows(
                        OwnerOnboardingException.class,
                        () ->
                                service.approveRequest(
                                        100L,
                                        "platform@example.com"
                                )
                );

        assertEquals(
                "PLATFORM_ADMIN account is not active",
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
    void existingOwnerEmailShouldBlockProvisioning() {

        arrangeRequestAndPlatformAdmin();

        when(
                appUserRepository.existsByEmail(
                        "owner@example.com"
                )
        ).thenReturn(true);

        OwnerOnboardingException exception =
                assertThrows(
                        OwnerOnboardingException.class,
                        () ->
                                service.approveRequest(
                                        100L,
                                        "platform@example.com"
                                )
                );

        assertEquals(
                "An InventoryFlow account already exists for the owner email",
                exception.getMessage()
        );

        verify(
                shopRepository,
                never()
        ).save(
                any(Shop.class)
        );

        verify(
                ownerInvitationRepository,
                never()
        ).save(
                any(OwnerInvitation.class)
        );
    }

    @Test
    void existingShopNameShouldBlockProvisioning() {

        arrangeRequestAndPlatformAdmin();

        when(
                appUserRepository.existsByEmail(
                        "owner@example.com"
                )
        ).thenReturn(false);

        when(
                shopRepository.existsByNameIgnoreCase(
                        "JavaShop"
                )
        ).thenReturn(true);

        OwnerOnboardingException exception =
                assertThrows(
                        OwnerOnboardingException.class,
                        () ->
                                service.approveRequest(
                                        100L,
                                        "platform@example.com"
                                )
                );

        assertEquals(
                "A Shop with this name already exists",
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
    void existingInvitationForRequestShouldBlockProvisioning() {

        arrangeRequestAndPlatformAdmin();

        when(
                appUserRepository.existsByEmail(
                        "owner@example.com"
                )
        ).thenReturn(false);

        when(
                shopRepository.existsByNameIgnoreCase(
                        "JavaShop"
                )
        ).thenReturn(false);

        when(
                ownerInvitationRepository
                        .existsByInvitedEmailIgnoreCaseAndStatus(
                                "owner@example.com",
                                OwnerInvitationStatus.PENDING
                        )
        ).thenReturn(false);

        when(
                ownerInvitationRepository
                        .existsByOnboardingRequest_Id(
                                100L
                        )
        ).thenReturn(true);

        OwnerOnboardingException exception =
                assertThrows(
                        OwnerOnboardingException.class,
                        () ->
                                service.approveRequest(
                                        100L,
                                        "platform@example.com"
                                )
                );

        assertEquals(
                "An owner invitation already exists for this request",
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
    void emailFailureShouldPropagateAndPreventSuccessfulResponse() {

        LocalDateTime invitationExpiresAt =
                LocalDateTime.now()
                        .plusHours(24);

        arrangeSuccessfulProvisioning(
                invitationExpiresAt
        );

        doThrow(
                new EmailSendException(
                        "Failed to send owner invitation email"
                )
        ).when(
                emailService
        ).sendOwnerInvitationEmail(
                "owner@example.com",
                "Ibrahim",
                "JavaShop",
                "raw-owner-token",
                24L
        );

        EmailSendException exception =
                assertThrows(
                        EmailSendException.class,
                        () ->
                                service.approveRequest(
                                        100L,
                                        "platform@example.com"
                                )
                );

        assertEquals(
                "Failed to send owner invitation email",
                exception.getMessage()
        );

        verify(
                shopRepository
        ).save(
                any(Shop.class)
        );

        verify(
                appUserRepository
        ).save(
                any(AppUser.class)
        );

        verify(
                ownerInvitationRepository
        ).save(
                any(OwnerInvitation.class)
        );
    }

    private void arrangeSuccessfulProvisioning(
            LocalDateTime invitationExpiresAt
    ) {
        arrangeRequestAndPlatformAdmin();

        when(
                ownerInvitationRepository
                        .existsByOnboardingRequest_Id(
                                100L
                        )
        ).thenReturn(false);

        when(
                appUserRepository.existsByEmail(
                        "owner@example.com"
                )
        ).thenReturn(false);

        when(
                shopRepository.existsByNameIgnoreCase(
                        "JavaShop"
                )
        ).thenReturn(false);

        when(
                ownerInvitationRepository
                        .existsByInvitedEmailIgnoreCaseAndStatus(
                                "owner@example.com",
                                OwnerInvitationStatus.PENDING
                        )
        ).thenReturn(false);

        when(
                shopRepository.save(
                        any(Shop.class)
                )
        ).thenAnswer(invocation -> {

            Shop shop =
                    invocation.getArgument(0);

            shop.setId(10L);

            return shop;
        });

        when(
                passwordEncoder.encode(
                        anyString()
                )
        ).thenReturn(
                "$2a$encoded-bootstrap-password"
        );

        when(
                appUserRepository.save(
                        any(AppUser.class)
                )
        ).thenAnswer(invocation -> {

            AppUser user =
                    invocation.getArgument(0);

            user.setId(20L);

            return user;
        });

        when(
                ownerInvitationTokenService
                        .generateToken()
        ).thenReturn(
                new OwnerInvitationTokenService
                        .GeneratedInvitationToken(
                        "raw-owner-token",
                        "a".repeat(64),
                        invitationExpiresAt
                )
        );

        when(
                ownerInvitationTokenService
                        .getExpirationHours()
        ).thenReturn(
                24L
        );

        when(
                ownerInvitationRepository.save(
                        any(OwnerInvitation.class)
                )
        ).thenAnswer(invocation -> {

            OwnerInvitation invitation =
                    invocation.getArgument(0);

            invitation.setId(30L);

            return invitation;
        });

        when(
                ownerOnboardingRequestRepository.save(
                        any(OwnerOnboardingRequest.class)
                )
        ).thenAnswer(invocation ->
                invocation.getArgument(0)
        );
    }

    private void arrangeRequestAndPlatformAdmin() {

        when(
                ownerOnboardingRequestRepository
                        .findWithReviewerById(
                                100L
                        )
        ).thenReturn(
                Optional.of(
                        pendingRequest
                )
        );

        when(
                appUserRepository.findByEmail(
                        "platform@example.com"
                )
        ).thenReturn(
                Optional.of(
                        platformAdmin
                )
        );
    }

    private OwnerOnboardingRequest createPendingRequest() {

        OwnerOnboardingRequest request =
                new OwnerOnboardingRequest();

        request.setId(100L);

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
                "Owner@Example.com"
        );

        request.setPhone(
                "9876543210"
        );

        request.setBusinessType(
                "Retail"
        );

        request.setAddress(
                "Chennai, Tamil Nadu"
        );

        request.setMessage(
                "Interested in InventoryFlow"
        );

        request.setRegistrationSource(
                RegistrationSource.WEBSITE
        );

        request.setStatus(
                OwnerOnboardingRequestStatus.PENDING
        );

        request.setReviewedByUser(null);
        request.setReviewedAt(null);
        request.setRejectionReason(null);

        return request;
    }

    private AppUser createPlatformAdmin() {

        AppUser user =
                new AppUser();

        user.setId(1L);

        user.setName(
                "Platform Admin"
        );

        user.setEmail(
                "platform@example.com"
        );

        user.setPassword(
                "$2a$platform-password"
        );

        user.setRole(
                Role.PLATFORM_ADMIN
        );

        user.setStatus(
                UserStatus.ACTIVE
        );

        user.setShop(null);
        user.setTokenVersion(0);
        user.setFailedLoginAttempts(0);
        user.setLockedUntil(null);

        return user;
    }
}