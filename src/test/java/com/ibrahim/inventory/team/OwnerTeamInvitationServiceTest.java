package com.ibrahim.inventory.team;

import com.ibrahim.inventory.common.enums.Role;
import com.ibrahim.inventory.common.enums.ShopStatus;
import com.ibrahim.inventory.common.enums.TeamInvitationStatus;
import com.ibrahim.inventory.common.enums.UserStatus;
import com.ibrahim.inventory.entity.Shop;
import com.ibrahim.inventory.exception.EmailAlreadyExistsException;
import com.ibrahim.inventory.exception.TeamInvitationException;
import com.ibrahim.inventory.team.dto.CreateTeamInvitationRequest;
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
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class OwnerTeamInvitationServiceTest {

    private TeamInvitationPermissionService permissionService;

    private TeamInvitationInputNormalizer inputNormalizer;

    private AppUserRepository appUserRepository;

    private TeamInvitationRepository teamInvitationRepository;

    private TeamInvitationTokenService tokenService;

    private TeamInvitationExpiryService expiryService;

    private TeamInvitationEmailService emailService;

    private TeamInvitationMapper mapper;

    private OwnerTeamInvitationService invitationService;

    @BeforeEach
    void setUp() {

        permissionService =
                mock(
                        TeamInvitationPermissionService.class
                );

        inputNormalizer =
                new TeamInvitationInputNormalizer();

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
        expiryService =
                mock(
                        TeamInvitationExpiryService.class
                );


        mapper =
                new TeamInvitationMapper();

        invitationService =
                new OwnerTeamInvitationService(
                        permissionService,
                        inputNormalizer,
                        appUserRepository,
                        teamInvitationRepository,
                        tokenService,
                        expiryService,
                        emailService,
                        mapper
                );
    }

    @Test
    void ownerShouldCreateAdminInvitation() {

        Shop shop =
                createShop();

        AppUser owner =
                createUser(
                        1L,
                        "JavaIbu",
                        "owner@example.com",
                        Role.OWNER,
                        shop
                );

        TeamInvitationPermissionService.ManagerContext context =
                new TeamInvitationPermissionService.ManagerContext(
                        owner,
                        shop
                );

        CreateTeamInvitationRequest request =
                new CreateTeamInvitationRequest(
                        "  Rahman  ",
                        "  RAHMAN@EXAMPLE.COM  ",
                        " admin ",
                        "  Welcome to JavaShop.  "
                );

        TeamInvitationTokenService.GeneratedInvitationToken
                generatedToken =
                new TeamInvitationTokenService
                        .GeneratedInvitationToken(
                        "raw-secure-token",
                        "a".repeat(64),
                        LocalDateTime.now()
                                .plusHours(72)
                );

        when(
                permissionService.requireOwner()
        ).thenReturn(context);

        when(
                appUserRepository.existsByEmail(
                        "rahman@example.com"
                )
        ).thenReturn(false);

        when(
                teamInvitationRepository
                        .existsByShop_IdAndInvitedEmailIgnoreCaseAndStatus(
                                shop.getId(),
                                "rahman@example.com",
                                TeamInvitationStatus.PENDING
                        )
        ).thenReturn(false);

        when(
                tokenService.generateToken()
        ).thenReturn(generatedToken);

        when(
                tokenService.getExpirationHours()
        ).thenReturn(72L);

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

        TeamInvitationActionResponse response =
                invitationService
                        .createInvitation(request);

        assertEquals(
                100L,
                response.invitationId()
        );

        assertEquals(
                shop.getId(),
                response.shopId()
        );

        assertEquals(
                "JavaShop",
                response.shopName()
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
                TeamInvitationStatus.PENDING,
                response.status()
        );

        assertNull(
                response.cancelledAt()
        );

        assertEquals(
                "ADMIN invitation sent successfully.",
                response.message()
        );

        ArgumentCaptor<TeamInvitation> invitationCaptor =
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
                owner,
                savedInvitation.getInvitedByUser()
        );

        assertEquals(
                "Rahman",
                savedInvitation.getInvitedName()
        );

        assertEquals(
                "rahman@example.com",
                savedInvitation.getInvitedEmail()
        );

        assertEquals(
                Role.ADMIN,
                savedInvitation.getInvitedRole()
        );

        assertEquals(
                "a".repeat(64),
                savedInvitation.getTokenHash()
        );

        assertEquals(
                TeamInvitationStatus.PENDING,
                savedInvitation.getStatus()
        );

        assertEquals(
                "Welcome to JavaShop.",
                savedInvitation.getMessage()
        );

        assertNull(
                savedInvitation.getCreatedUser()
        );

        verify(
                permissionService
        ).validateOwnerInvitedRole(
                Role.ADMIN
        );

        verify(
                emailService
        ).sendTeamInvitation(
                "rahman@example.com",
                "Rahman",
                Role.ADMIN,
                "JavaShop",
                "JavaIbu",
                "Welcome to JavaShop.",
                "raw-secure-token",
                72L
        );
    }

    @Test
    void ownerShouldCreateStaffInvitation() {

        Shop shop =
                createShop();

        AppUser owner =
                createUser(
                        1L,
                        "JavaIbu",
                        "owner@example.com",
                        Role.OWNER,
                        shop
                );

        TeamInvitationPermissionService.ManagerContext context =
                new TeamInvitationPermissionService.ManagerContext(
                        owner,
                        shop
                );

        CreateTeamInvitationRequest request =
                new CreateTeamInvitationRequest(
                        "Arjun",
                        "arjun@example.com",
                        "STAFF",
                        null
                );

        TeamInvitationTokenService.GeneratedInvitationToken
                generatedToken =
                new TeamInvitationTokenService
                        .GeneratedInvitationToken(
                        "raw-staff-token",
                        "b".repeat(64),
                        LocalDateTime.now()
                                .plusHours(72)
                );

        when(
                permissionService.requireOwner()
        ).thenReturn(context);

        when(
                appUserRepository.existsByEmail(
                        "arjun@example.com"
                )
        ).thenReturn(false);

        when(
                teamInvitationRepository
                        .existsByShop_IdAndInvitedEmailIgnoreCaseAndStatus(
                                shop.getId(),
                                "arjun@example.com",
                                TeamInvitationStatus.PENDING
                        )
        ).thenReturn(false);

        when(
                tokenService.generateToken()
        ).thenReturn(generatedToken);

        when(
                tokenService.getExpirationHours()
        ).thenReturn(72L);

        when(
                teamInvitationRepository.save(
                        any(TeamInvitation.class)
                )
        ).thenAnswer(invocation -> {

            TeamInvitation invitation =
                    invocation.getArgument(0);

            invitation.setId(101L);

            return invitation;
        });

        TeamInvitationActionResponse response =
                invitationService
                        .createInvitation(request);

        assertEquals(
                Role.STAFF,
                response.invitedRole()
        );

        assertEquals(
                "STAFF invitation sent successfully.",
                response.message()
        );

        verify(
                emailService
        ).sendTeamInvitation(
                "arjun@example.com",
                "Arjun",
                Role.STAFF,
                "JavaShop",
                "JavaIbu",
                null,
                "raw-staff-token",
                72L
        );
    }

    @Test
    void existingUserEmailShouldBeRejected() {

        Shop shop =
                createShop();

        AppUser owner =
                createUser(
                        1L,
                        "JavaIbu",
                        "owner@example.com",
                        Role.OWNER,
                        shop
                );

        TeamInvitationPermissionService.ManagerContext context =
                new TeamInvitationPermissionService.ManagerContext(
                        owner,
                        shop
                );

        CreateTeamInvitationRequest request =
                new CreateTeamInvitationRequest(
                        "Rahman",
                        "rahman@example.com",
                        "ADMIN",
                        null
                );

        when(
                permissionService.requireOwner()
        ).thenReturn(context);

        when(
                appUserRepository.existsByEmail(
                        "rahman@example.com"
                )
        ).thenReturn(true);

        assertThrows(
                EmailAlreadyExistsException.class,
                () ->
                        invitationService
                                .createInvitation(request)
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
        ).sendTeamInvitation(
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
    void duplicatePendingInvitationShouldBeRejected() {

        Shop shop =
                createShop();

        AppUser owner =
                createUser(
                        1L,
                        "JavaIbu",
                        "owner@example.com",
                        Role.OWNER,
                        shop
                );

        TeamInvitationPermissionService.ManagerContext context =
                new TeamInvitationPermissionService.ManagerContext(
                        owner,
                        shop
                );

        CreateTeamInvitationRequest request =
                new CreateTeamInvitationRequest(
                        "Arjun",
                        "arjun@example.com",
                        "STAFF",
                        null
                );

        when(
                permissionService.requireOwner()
        ).thenReturn(context);

        when(
                appUserRepository.existsByEmail(
                        "arjun@example.com"
                )
        ).thenReturn(false);

        when(
                teamInvitationRepository
                        .existsByShop_IdAndInvitedEmailIgnoreCaseAndStatus(
                                shop.getId(),
                                "arjun@example.com",
                                TeamInvitationStatus.PENDING
                        )
        ).thenReturn(true);

        TeamInvitationException exception =
                assertThrows(
                        TeamInvitationException.class,
                        () ->
                                invitationService
                                        .createInvitation(request)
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

        verify(
                emailService,
                never()
        ).sendTeamInvitation(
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
    void ownerRoleShouldBeRejectedBeforeSaving() {

        Shop shop =
                createShop();

        AppUser owner =
                createUser(
                        1L,
                        "JavaIbu",
                        "owner@example.com",
                        Role.OWNER,
                        shop
                );

        TeamInvitationPermissionService.ManagerContext context =
                new TeamInvitationPermissionService.ManagerContext(
                        owner,
                        shop
                );

        CreateTeamInvitationRequest request =
                new CreateTeamInvitationRequest(
                        "Second Owner",
                        "owner2@example.com",
                        "OWNER",
                        null
                );

        when(
                permissionService.requireOwner()
        ).thenReturn(context);

        assertThrows(
                TeamInvitationException.class,
                () ->
                        invitationService
                                .createInvitation(request)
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
        ).sendTeamInvitation(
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

    private Shop createShop() {

        Shop shop =
                new Shop();

        shop.setId(10L);
        shop.setName("JavaShop");
        shop.setStatus(ShopStatus.TRIAL);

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
        user.setStatus(UserStatus.ACTIVE);
        user.setShop(shop);
        user.setTokenVersion(0);
        user.setFailedLoginAttempts(0);

        return user;
    }
}