package com.ibrahim.inventory.team;

import com.ibrahim.inventory.common.enums.Role;
import com.ibrahim.inventory.common.enums.ShopStatus;
import com.ibrahim.inventory.common.enums.TeamInvitationStatus;
import com.ibrahim.inventory.common.enums.UserStatus;
import com.ibrahim.inventory.entity.Shop;
import com.ibrahim.inventory.exception.EmailAlreadyExistsException;
import com.ibrahim.inventory.exception.TeamInvitationException;
import com.ibrahim.inventory.team.dto.CreateAdminStaffInvitationRequest;
import com.ibrahim.inventory.team.dto.TeamInvitationActionResponse;
import com.ibrahim.inventory.user.AppUser;
import com.ibrahim.inventory.user.AppUserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ibrahim.inventory.team.dto.TeamInvitationResponse;
import com.ibrahim.inventory.team.dto.TeamInvitationSummaryResponse;

import java.util.List;
import java.util.Optional;

class AdminStaffInvitationServiceTest {

    private TeamInvitationPermissionService
            permissionService;

    private TeamInvitationInputNormalizer
            inputNormalizer;

    private AppUserRepository
            appUserRepository;

    private TeamInvitationRepository
            teamInvitationRepository;

    private TeamInvitationTokenService
            tokenService;

    private TeamInvitationEmailService
            emailService;

    private TeamInvitationMapper
            mapper;

    private AdminStaffInvitationService
            service;

    private Shop shop;

    private AppUser admin;

    private TeamInvitationPermissionService.ManagerContext
            adminContext;

    private TeamInvitationExpiryService
            expiryService;

    @BeforeEach
    void setUp() {
        permissionService =
                mock(
                        TeamInvitationPermissionService.class
                );

        inputNormalizer =
                mock(
                        TeamInvitationInputNormalizer.class
                );

        appUserRepository =
                mock(
                        AppUserRepository.class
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

        mapper =
                mock(
                        TeamInvitationMapper.class
                );

        expiryService =
                mock(
                        TeamInvitationExpiryService.class
                );

        service =
                new AdminStaffInvitationService(
                        permissionService,
                        inputNormalizer,
                        appUserRepository,
                        teamInvitationRepository,
                        tokenService,
                        expiryService,
                        emailService,
                        mapper
                );

        shop =
                createShop();

        admin =
                createAdmin();

        adminContext =
                new TeamInvitationPermissionService
                        .ManagerContext(
                        admin,
                        shop
                );
    }

    @Test
    void adminShouldCreateStaffInvitation() {

        CreateAdminStaffInvitationRequest request =
                new CreateAdminStaffInvitationRequest(
                        "Arun Staff",
                        " ARUN.STAFF@EXAMPLE.COM ",
                        "Welcome to the JavaShop team."
                );

        TeamInvitationInputNormalizer
                .NormalizedTeamInvitationInput input =
                new TeamInvitationInputNormalizer
                        .NormalizedTeamInvitationInput(
                        "Arun Staff",
                        "arun.staff@example.com",
                        Role.STAFF,
                        "Welcome to the JavaShop team."
                );

        LocalDateTime expiresAt =
                LocalDateTime.now()
                        .plusHours(72);

        TeamInvitationTokenService.GeneratedInvitationToken
                generatedToken =
                new TeamInvitationTokenService
                        .GeneratedInvitationToken(
                        "raw-staff-token",
                        "a".repeat(64),
                        expiresAt
                );

        TeamInvitationActionResponse expectedResponse =
                new TeamInvitationActionResponse(
                        100L,
                        4L,
                        "JavaShop",
                        "Arun Staff",
                        "arun.staff@example.com",
                        Role.STAFF,
                        TeamInvitationStatus.PENDING,
                        expiresAt,
                        null,
                        "STAFF invitation sent successfully."
                );

        when(
                permissionService.requireAdmin()
        ).thenReturn(
                adminContext
        );

        when(
                inputNormalizer.normalizeAdminRequest(
                        request.getName(),
                        request.getEmail(),
                        request.getMessage()
                )
        ).thenReturn(
                input
        );

        when(
                permissionService.getAdminInvitedRole()
        ).thenReturn(
                Role.STAFF
        );

        when(
                appUserRepository.existsByEmail(
                        "arun.staff@example.com"
                )
        ).thenReturn(false);

        when(
                teamInvitationRepository
                        .existsByShop_IdAndInvitedEmailIgnoreCaseAndStatus(
                                4L,
                                "arun.staff@example.com",
                                TeamInvitationStatus.PENDING
                        )
        ).thenReturn(false);

        when(
                tokenService.generateToken()
        ).thenReturn(
                generatedToken
        );

        when(
                tokenService.getExpirationHours()
        ).thenReturn(
                72L
        );

        when(
                teamInvitationRepository.save(
                        any(TeamInvitation.class)
                )
        ).thenAnswer(invocation -> {

            TeamInvitation invitation =
                    invocation.getArgument(0);

            invitation.setId(100L);

            return invitation;
        });

        when(
                mapper.toActionResponse(
                        any(TeamInvitation.class),
                        org.mockito.ArgumentMatchers.eq(
                                "STAFF invitation sent successfully."
                        )
                )
        ).thenReturn(
                expectedResponse
        );

        TeamInvitationActionResponse response =
                service.createInvitation(
                        request
                );

        assertEquals(
                100L,
                response.invitationId()
        );

        assertEquals(
                Role.STAFF,
                response.invitedRole()
        );

        assertEquals(
                TeamInvitationStatus.PENDING,
                response.status()
        );

        ArgumentCaptor<TeamInvitation>
                invitationCaptor =
                ArgumentCaptor.forClass(
                        TeamInvitation.class
                );

        verify(
                teamInvitationRepository
        ).save(
                invitationCaptor.capture()
        );

        TeamInvitation savedInvitation =
                invitationCaptor.getValue();

        assertEquals(
                shop,
                savedInvitation.getShop()
        );

        assertEquals(
                admin,
                savedInvitation.getInvitedByUser()
        );

        assertEquals(
                "Arun Staff",
                savedInvitation.getInvitedName()
        );

        assertEquals(
                "arun.staff@example.com",
                savedInvitation.getInvitedEmail()
        );

        assertEquals(
                Role.STAFF,
                savedInvitation.getInvitedRole()
        );

        assertEquals(
                TeamInvitationStatus.PENDING,
                savedInvitation.getStatus()
        );

        assertEquals(
                "a".repeat(64),
                savedInvitation.getTokenHash()
        );

        assertEquals(
                expiresAt,
                savedInvitation.getExpiresAt()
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

        assertNull(
                savedInvitation.getCreatedUser()
        );

        verify(
                emailService
        ).sendTeamInvitation(
                "arun.staff@example.com",
                "Arun Staff",
                Role.STAFF,
                "JavaShop",
                "Shop Admin",
                "Welcome to the JavaShop team.",
                "raw-staff-token",
                72L
        );
    }

    @Test
    void nullRequestShouldBeRejected() {

        TeamInvitationException exception =
                assertThrows(
                        TeamInvitationException.class,
                        () ->
                                service.createInvitation(
                                        null
                                )
                );

        assertEquals(
                "STAFF invitation request is required",
                exception.getMessage()
        );

        verify(
                permissionService,
                never()
        ).requireAdmin();
    }

    @Test
    void existingUserEmailShouldBeRejected() {

        CreateAdminStaffInvitationRequest request =
                createRequest();

        arrangeNormalizedRequest();

        when(
                appUserRepository.existsByEmail(
                        "staff@example.com"
                )
        ).thenReturn(true);

        assertThrows(
                EmailAlreadyExistsException.class,
                () ->
                        service.createInvitation(
                                request
                        )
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
    }

    @Test
    void duplicatePendingInvitationShouldBeRejected() {

        CreateAdminStaffInvitationRequest request =
                createRequest();

        arrangeNormalizedRequest();

        when(
                appUserRepository.existsByEmail(
                        "staff@example.com"
                )
        ).thenReturn(false);

        when(
                teamInvitationRepository
                        .existsByShop_IdAndInvitedEmailIgnoreCaseAndStatus(
                                4L,
                                "staff@example.com",
                                TeamInvitationStatus.PENDING
                        )
        ).thenReturn(true);

        TeamInvitationException exception =
                assertThrows(
                        TeamInvitationException.class,
                        () ->
                                service.createInvitation(
                                        request
                                )
                );

        assertEquals(
                "A pending invitation already exists for this email",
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
    }

    @Test
    void nonStaffPermissionRoleShouldBeRejected() {

        CreateAdminStaffInvitationRequest request =
                createRequest();

        TeamInvitationInputNormalizer
                .NormalizedTeamInvitationInput input =
                new TeamInvitationInputNormalizer
                        .NormalizedTeamInvitationInput(
                        "Staff User",
                        "staff@example.com",
                        Role.STAFF,
                        null
                );

        when(
                permissionService.requireAdmin()
        ).thenReturn(
                adminContext
        );

        when(
                inputNormalizer.normalizeAdminRequest(
                        request.getName(),
                        request.getEmail(),
                        request.getMessage()
                )
        ).thenReturn(
                input
        );

        when(
                permissionService.getAdminInvitedRole()
        ).thenReturn(
                Role.ADMIN
        );

        TeamInvitationException exception =
                assertThrows(
                        TeamInvitationException.class,
                        () ->
                                service.createInvitation(
                                        request
                                )
                );

        assertEquals(
                "ADMIN may invite only STAFF users",
                exception.getMessage()
        );

        verify(
                appUserRepository,
                never()
        ).existsByEmail(
                "staff@example.com"
        );

        verify(
                tokenService,
                never()
        ).generateToken();
    }

    @Test
    void nonStaffNormalizedRoleShouldBeRejected() {

        CreateAdminStaffInvitationRequest request =
                createRequest();

        TeamInvitationInputNormalizer
                .NormalizedTeamInvitationInput input =
                new TeamInvitationInputNormalizer
                        .NormalizedTeamInvitationInput(
                        "Staff User",
                        "staff@example.com",
                        Role.ADMIN,
                        null
                );

        when(
                permissionService.requireAdmin()
        ).thenReturn(
                adminContext
        );

        when(
                inputNormalizer.normalizeAdminRequest(
                        request.getName(),
                        request.getEmail(),
                        request.getMessage()
                )
        ).thenReturn(
                input
        );

        when(
                permissionService.getAdminInvitedRole()
        ).thenReturn(
                Role.STAFF
        );

        TeamInvitationException exception =
                assertThrows(
                        TeamInvitationException.class,
                        () ->
                                service.createInvitation(
                                        request
                                )
                );

        assertEquals(
                "ADMIN may invite only STAFF users",
                exception.getMessage()
        );

        verify(
                tokenService,
                never()
        ).generateToken();
    }

    @Test
    void adminShouldListOnlyStaffInvitations() {

        TeamInvitation invitation =
                createInvitation(
                        100L,
                        Role.STAFF,
                        TeamInvitationStatus.PENDING
                );

        TeamInvitationResponse mappedResponse =
                createInvitationResponse(
                        invitation
                );

        when(
                permissionService.requireAdmin()
        ).thenReturn(
                adminContext
        );

        when(
                teamInvitationRepository
                        .findAllByShop_IdAndInvitedRoleOrderByCreatedAtDesc(
                                4L,
                                Role.STAFF
                        )
        ).thenReturn(
                List.of(invitation)
        );

        when(
                mapper.toResponse(
                        invitation
                )
        ).thenReturn(
                mappedResponse
        );

        List<TeamInvitationResponse> responses =
                service.getInvitations(
                        null
                );

        assertEquals(
                1,
                responses.size()
        );

        assertEquals(
                Role.STAFF,
                responses.getFirst()
                        .invitedRole()
        );

        verify(
                expiryService
        ).expireElapsedPendingInvitationsForShop(
                4L
        );

        verify(
                teamInvitationRepository
        ).findAllByShop_IdAndInvitedRoleOrderByCreatedAtDesc(
                4L,
                Role.STAFF
        );
    }

    @Test
    void adminShouldFilterStaffInvitationsByStatus() {

        TeamInvitation invitation =
                createInvitation(
                        100L,
                        Role.STAFF,
                        TeamInvitationStatus.ACCEPTED
                );

        when(
                permissionService.requireAdmin()
        ).thenReturn(
                adminContext
        );

        when(
                teamInvitationRepository
                        .findAllByShop_IdAndInvitedRoleAndStatusOrderByCreatedAtDesc(
                                4L,
                                Role.STAFF,
                                TeamInvitationStatus.ACCEPTED
                        )
        ).thenReturn(
                List.of(invitation)
        );

        when(
                mapper.toResponse(
                        invitation
                )
        ).thenReturn(
                createInvitationResponse(
                        invitation
                )
        );

        List<TeamInvitationResponse> responses =
                service.getInvitations(
                        TeamInvitationStatus.ACCEPTED
                );

        assertEquals(
                1,
                responses.size()
        );

        assertEquals(
                TeamInvitationStatus.ACCEPTED,
                responses.getFirst()
                        .status()
        );
    }

    @Test
    void adminShouldViewStaffInvitationDetail() {

        TeamInvitation invitation =
                createInvitation(
                        100L,
                        Role.STAFF,
                        TeamInvitationStatus.PENDING
                );

        TeamInvitationResponse mappedResponse =
                createInvitationResponse(
                        invitation
                );

        when(
                permissionService.requireAdmin()
        ).thenReturn(
                adminContext
        );

        when(
                teamInvitationRepository
                        .findWithRelationsByIdAndShop_Id(
                                100L,
                                4L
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
                mapper.toResponse(
                        invitation
                )
        ).thenReturn(
                mappedResponse
        );

        TeamInvitationResponse response =
                service.getInvitationById(
                        100L
                );

        assertEquals(
                100L,
                response.id()
        );

        assertEquals(
                Role.STAFF,
                response.invitedRole()
        );

        verify(
                permissionService
        ).validateAdminInvitation(
                adminContext,
                invitation
        );
    }

    @Test
    void crossShopInvitationShouldReturnNotFound() {

        when(
                permissionService.requireAdmin()
        ).thenReturn(
                adminContext
        );

        when(
                teamInvitationRepository
                        .findWithRelationsByIdAndShop_Id(
                                999L,
                                4L
                        )
        ).thenReturn(
                Optional.empty()
        );

        TeamInvitationException exception =
                assertThrows(
                        TeamInvitationException.class,
                        () ->
                                service.getInvitationById(
                                        999L
                                )
                );

        assertEquals(
                "Team invitation not found",
                exception.getMessage()
        );
    }

    @Test
    void adminShouldReceiveStaffOnlySummary() {

        when(
                permissionService.requireAdmin()
        ).thenReturn(
                adminContext
        );

        when(
                teamInvitationRepository
                        .countByShop_IdAndInvitedRole(
                                4L,
                                Role.STAFF
                        )
        ).thenReturn(10L);

        when(
                teamInvitationRepository
                        .countByShop_IdAndInvitedRoleAndStatus(
                                4L,
                                Role.STAFF,
                                TeamInvitationStatus.PENDING
                        )
        ).thenReturn(2L);

        when(
                teamInvitationRepository
                        .countByShop_IdAndInvitedRoleAndStatus(
                                4L,
                                Role.STAFF,
                                TeamInvitationStatus.ACCEPTED
                        )
        ).thenReturn(3L);

        when(
                teamInvitationRepository
                        .countByShop_IdAndInvitedRoleAndStatus(
                                4L,
                                Role.STAFF,
                                TeamInvitationStatus.EXPIRED
                        )
        ).thenReturn(1L);

        when(
                teamInvitationRepository
                        .countByShop_IdAndInvitedRoleAndStatus(
                                4L,
                                Role.STAFF,
                                TeamInvitationStatus.DECLINED
                        )
        ).thenReturn(2L);

        when(
                teamInvitationRepository
                        .countByShop_IdAndInvitedRoleAndStatus(
                                4L,
                                Role.STAFF,
                                TeamInvitationStatus.CANCELLED
                        )
        ).thenReturn(2L);

        TeamInvitationSummaryResponse response =
                service.getInvitationSummary();

        assertEquals(
                10L,
                response.totalInvitations()
        );

        assertEquals(
                0L,
                response.adminInvitations()
        );

        assertEquals(
                10L,
                response.staffInvitations()
        );

        assertEquals(
                2L,
                response.pendingInvitations()
        );
    }

    @Test
    void adminShouldResendPendingStaffInvitation() {

        TeamInvitation invitation =
                createInvitation(
                        100L,
                        Role.STAFF,
                        TeamInvitationStatus.PENDING
                );

        LocalDateTime renewedExpiry =
                LocalDateTime.now()
                        .plusHours(72);

        TeamInvitationTokenService.GeneratedInvitationToken
                generatedToken =
                new TeamInvitationTokenService
                        .GeneratedInvitationToken(
                        "renewed-raw-token",
                        "b".repeat(64),
                        renewedExpiry
                );

        TeamInvitationActionResponse mappedResponse =
                new TeamInvitationActionResponse(
                        100L,
                        4L,
                        "JavaShop",
                        "Staff User",
                        "staff@example.com",
                        Role.STAFF,
                        TeamInvitationStatus.PENDING,
                        renewedExpiry,
                        null,
                        "STAFF invitation resent successfully."
                );

        when(
                permissionService.requireAdmin()
        ).thenReturn(
                adminContext
        );

        when(
                teamInvitationRepository
                        .findWithRelationsByIdAndShop_Id(
                                100L,
                                4L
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
        ).thenReturn(
                72L
        );

        when(
                teamInvitationRepository.save(
                        invitation
                )
        ).thenReturn(
                invitation
        );

        when(
                mapper.toActionResponse(
                        invitation,
                        "STAFF invitation resent successfully."
                )
        ).thenReturn(
                mappedResponse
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
                "b".repeat(64),
                invitation.getTokenHash()
        );

        assertEquals(
                renewedExpiry,
                invitation.getExpiresAt()
        );

        verify(
                permissionService
        ).validateAdminInvitation(
                adminContext,
                invitation
        );

        verify(
                emailService
        ).resendTeamInvitation(
                "staff@example.com",
                "Staff User",
                Role.STAFF,
                "JavaShop",
                "Shop Admin",
                null,
                "renewed-raw-token",
                72L
        );
    }

    @Test
    void acceptedStaffInvitationShouldNotBeResent() {

        TeamInvitation invitation =
                createInvitation(
                        100L,
                        Role.STAFF,
                        TeamInvitationStatus.ACCEPTED
                );

        arrangeInvitationLookup(
                invitation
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
    }

    @Test
    void adminShouldCancelPendingStaffInvitation() {

        TeamInvitation invitation =
                createInvitation(
                        100L,
                        Role.STAFF,
                        TeamInvitationStatus.PENDING
                );

        TeamInvitationTokenService.GeneratedInvitationToken
                invalidationToken =
                new TeamInvitationTokenService
                        .GeneratedInvitationToken(
                        "discarded-token",
                        "c".repeat(64),
                        LocalDateTime.now()
                                .plusHours(72)
                );

        TeamInvitationActionResponse mappedResponse =
                new TeamInvitationActionResponse(
                        100L,
                        4L,
                        "JavaShop",
                        "Staff User",
                        "staff@example.com",
                        Role.STAFF,
                        TeamInvitationStatus.CANCELLED,
                        invitation.getExpiresAt(),
                        LocalDateTime.now(),
                        "STAFF invitation cancelled successfully."
                );

        arrangeInvitationLookup(
                invitation
        );

        when(
                tokenService.generateToken()
        ).thenReturn(
                invalidationToken
        );

        when(
                teamInvitationRepository.save(
                        invitation
                )
        ).thenReturn(
                invitation
        );

        when(
                mapper.toActionResponse(
                        invitation,
                        "STAFF invitation cancelled successfully."
                )
        ).thenReturn(
                mappedResponse
        );

        TeamInvitationActionResponse response =
                service.cancelInvitation(
                        100L
                );

        assertEquals(
                TeamInvitationStatus.CANCELLED,
                invitation.getStatus()
        );

        assertEquals(
                "c".repeat(64),
                invitation.getTokenHash()
        );

        assertEquals(
                TeamInvitationStatus.CANCELLED,
                response.status()
        );
    }

    @Test
    void adminRoleInvitationShouldBeRejected() {

        TeamInvitation invitation =
                createInvitation(
                        100L,
                        Role.ADMIN,
                        TeamInvitationStatus.PENDING
                );

        arrangeInvitationLookup(
                invitation
        );

        org.mockito.Mockito.doThrow(
                TeamInvitationException.forbidden(
                        "ADMIN may manage only STAFF invitations"
                )
        ).when(
                permissionService
        ).validateAdminInvitation(
                adminContext,
                invitation
        );

        TeamInvitationException exception =
                assertThrows(
                        TeamInvitationException.class,
                        () ->
                                service.getInvitationById(
                                        100L
                                )
                );

        assertEquals(
                "ADMIN may manage only STAFF invitations",
                exception.getMessage()
        );

        verify(
                mapper,
                never()
        ).toResponse(
                invitation
        );
    }

    private void arrangeNormalizedRequest() {

        when(
                permissionService.requireAdmin()
        ).thenReturn(
                adminContext
        );

        when(
                inputNormalizer.normalizeAdminRequest(
                        "Staff User",
                        "staff@example.com",
                        null
                )
        ).thenReturn(
                new TeamInvitationInputNormalizer
                        .NormalizedTeamInvitationInput(
                        "Staff User",
                        "staff@example.com",
                        Role.STAFF,
                        null
                )
        );

        when(
                permissionService.getAdminInvitedRole()
        ).thenReturn(
                Role.STAFF
        );
    }

    private CreateAdminStaffInvitationRequest
    createRequest() {
        return new CreateAdminStaffInvitationRequest(
                "Staff User",
                "staff@example.com",
                null
        );
    }

    private Shop createShop() {

        Shop createdShop =
                new Shop();

        createdShop.setId(4L);
        createdShop.setName(
                "JavaShop"
        );
        createdShop.setStatus(
                ShopStatus.ACTIVE
        );

        return createdShop;
    }

    private AppUser createAdmin() {

        AppUser createdAdmin =
                new AppUser();

        createdAdmin.setId(29L);
        createdAdmin.setName(
                "Shop Admin"
        );
        createdAdmin.setEmail(
                "admin@example.com"
        );
        createdAdmin.setPassword(
                "$2a$encoded-password"
        );
        createdAdmin.setRole(
                Role.ADMIN
        );
        createdAdmin.setStatus(
                UserStatus.ACTIVE
        );
        createdAdmin.setShop(
                shop
        );
        createdAdmin.setTokenVersion(0);
        createdAdmin.setFailedLoginAttempts(0);

        return createdAdmin;
    }

    private void arrangeInvitationLookup(
            TeamInvitation invitation
    ) {
        when(
                permissionService.requireAdmin()
        ).thenReturn(
                adminContext
        );

        when(
                teamInvitationRepository
                        .findWithRelationsByIdAndShop_Id(
                                invitation.getId(),
                                4L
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
    }

    private TeamInvitation createInvitation(
            Long id,
            Role invitedRole,
            TeamInvitationStatus status
    ) {
        TeamInvitation invitation =
                new TeamInvitation();

        invitation.setId(id);
        invitation.setShop(shop);
        invitation.setInvitedName(
                "Staff User"
        );
        invitation.setInvitedEmail(
                "staff@example.com"
        );
        invitation.setInvitedRole(
                invitedRole
        );
        invitation.setTokenHash(
                "a".repeat(64)
        );
        invitation.setStatus(
                status
        );
        invitation.setInvitedByUser(
                admin
        );
        invitation.setMessage(null);
        invitation.setExpiresAt(
                LocalDateTime.now()
                        .plusHours(72)
        );

        return invitation;
    }

    private TeamInvitationResponse
    createInvitationResponse(
            TeamInvitation invitation
    ) {
        return new TeamInvitationResponse(
                invitation.getId(),
                4L,
                "JavaShop",
                invitation.getInvitedName(),
                invitation.getInvitedEmail(),
                invitation.getInvitedRole(),
                invitation.getStatus(),
                invitation.getMessage(),
                invitation.getExpiresAt(),
                invitation.getAcceptedAt(),
                invitation.getDeclinedAt(),
                invitation.getCancelledAt(),
                29L,
                "Shop Admin",
                "admin@example.com",
                Role.ADMIN,
                null,
                null,
                null,
                null,
                null,
                null,
                null
        );
    }
}