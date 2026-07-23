package com.ibrahim.inventory.team;

import com.ibrahim.inventory.common.enums.Role;
import com.ibrahim.inventory.common.enums.ShopStatus;
import com.ibrahim.inventory.common.enums.TeamInvitationStatus;
import com.ibrahim.inventory.common.enums.UserStatus;
import com.ibrahim.inventory.entity.Shop;
import com.ibrahim.inventory.exception.TeamInvitationException;
import com.ibrahim.inventory.team.dto.TeamInvitationResponse;
import com.ibrahim.inventory.team.dto.TeamInvitationSummaryResponse;
import com.ibrahim.inventory.user.AppUser;
import com.ibrahim.inventory.user.AppUserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class OwnerTeamInvitationQueryServiceTest {

    private TeamInvitationPermissionService
            permissionService;

    private AppUserRepository
            appUserRepository;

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

        appUserRepository =
                mock(
                        AppUserRepository.class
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
                        appUserRepository,
                        repository,
                        tokenService,
                        expiryService,
                        emailService,
                        new TeamInvitationMapper()
                );

        shop =
                createShop();

        owner =
                createOwner(
                        shop
                );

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
    void ownerShouldListAllShopInvitations() {

        TeamInvitation adminInvitation =
                createInvitation(
                        100L,
                        Role.ADMIN,
                        TeamInvitationStatus.PENDING
                );

        TeamInvitation staffInvitation =
                createInvitation(
                        101L,
                        Role.STAFF,
                        TeamInvitationStatus.ACCEPTED
                );

        when(
                repository
                        .findAllByShop_IdOrderByCreatedAtDesc(
                                shop.getId()
                        )
        ).thenReturn(
                List.of(
                        adminInvitation,
                        staffInvitation
                )
        );

        List<TeamInvitationResponse> responses =
                service.getInvitations(
                        null,
                        null
                );

        assertEquals(
                2,
                responses.size()
        );

        assertEquals(
                Role.ADMIN,
                responses.get(0)
                        .invitedRole()
        );

        assertEquals(
                Role.STAFF,
                responses.get(1)
                        .invitedRole()
        );

        verify(expiryService)
                .expireElapsedPendingInvitationsForShop(
                        shop.getId()
                );
    }

    @Test
    void ownerShouldFilterInvitationsByStatus() {

        TeamInvitation invitation =
                createInvitation(
                        100L,
                        Role.ADMIN,
                        TeamInvitationStatus.PENDING
                );

        when(
                repository
                        .findAllByShop_IdAndStatusOrderByCreatedAtDesc(
                                shop.getId(),
                                TeamInvitationStatus.PENDING
                        )
        ).thenReturn(
                List.of(invitation)
        );

        List<TeamInvitationResponse> responses =
                service.getInvitations(
                        TeamInvitationStatus.PENDING,
                        null
                );

        assertEquals(
                1,
                responses.size()
        );

        assertEquals(
                TeamInvitationStatus.PENDING,
                responses.getFirst()
                        .status()
        );
    }

    @Test
    void ownerShouldFilterInvitationsByRole() {

        TeamInvitation invitation =
                createInvitation(
                        100L,
                        Role.STAFF,
                        TeamInvitationStatus.PENDING
                );

        when(
                repository
                        .findAllByShop_IdAndInvitedRoleOrderByCreatedAtDesc(
                                shop.getId(),
                                Role.STAFF
                        )
        ).thenReturn(
                List.of(invitation)
        );

        List<TeamInvitationResponse> responses =
                service.getInvitations(
                        null,
                        Role.STAFF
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
    }

    @Test
    void ownerShouldFilterByRoleAndStatus() {

        TeamInvitation invitation =
                createInvitation(
                        100L,
                        Role.ADMIN,
                        TeamInvitationStatus.EXPIRED
                );

        when(
                repository
                        .findAllByShop_IdAndInvitedRoleAndStatusOrderByCreatedAtDesc(
                                shop.getId(),
                                Role.ADMIN,
                                TeamInvitationStatus.EXPIRED
                        )
        ).thenReturn(
                List.of(invitation)
        );

        List<TeamInvitationResponse> responses =
                service.getInvitations(
                        TeamInvitationStatus.EXPIRED,
                        Role.ADMIN
                );

        assertEquals(
                1,
                responses.size()
        );

        assertEquals(
                Role.ADMIN,
                responses.getFirst()
                        .invitedRole()
        );

        assertEquals(
                TeamInvitationStatus.EXPIRED,
                responses.getFirst()
                        .status()
        );
    }

    @Test
    void invalidRoleFilterShouldBeRejected() {

        TeamInvitationException exception =
                assertThrows(
                        TeamInvitationException.class,
                        () ->
                                service.getInvitations(
                                        null,
                                        Role.OWNER
                                )
                );

        assertEquals(
                "Invitation role filter must be ADMIN or STAFF",
                exception.getMessage()
        );
    }

    @Test
    void ownerShouldGetInvitationFromOwnShop() {

        TeamInvitation invitation =
                createInvitation(
                        100L,
                        Role.ADMIN,
                        TeamInvitationStatus.PENDING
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

        TeamInvitationResponse response =
                service.getInvitationById(
                        100L
                );

        assertEquals(
                100L,
                response.id()
        );

        assertEquals(
                shop.getId(),
                response.shopId()
        );

        verify(permissionService)
                .validateOwnerInvitation(
                        managerContext,
                        invitation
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
                                service.getInvitationById(
                                        900L
                                )
                );

        assertEquals(
                "Team invitation not found",
                exception.getMessage()
        );
    }

    @Test
    void elapsedDetailInvitationShouldBeUpdatedAndReloaded() {

        TeamInvitation pendingInvitation =
                createInvitation(
                        100L,
                        Role.ADMIN,
                        TeamInvitationStatus.PENDING
                );

        TeamInvitation expiredInvitation =
                createInvitation(
                        100L,
                        Role.ADMIN,
                        TeamInvitationStatus.EXPIRED
                );

        when(
                repository
                        .findWithRelationsByIdAndShop_Id(
                                100L,
                                shop.getId()
                        )
        ).thenReturn(
                Optional.of(pendingInvitation),
                Optional.of(expiredInvitation)
        );

        when(
                expiryService
                        .isElapsedPendingInvitation(
                                pendingInvitation
                        )
        ).thenReturn(true);

        TeamInvitationResponse response =
                service.getInvitationById(
                        100L
                );

        verify(expiryService)
                .markExpired(
                        100L
                );

        assertEquals(
                TeamInvitationStatus.EXPIRED,
                response.status()
        );
    }

    @Test
    void ownerShouldReceiveInvitationSummary() {

        when(
                repository.countByShop_Id(
                        shop.getId()
                )
        ).thenReturn(12L);

        when(
                repository.countByShop_IdAndStatus(
                        shop.getId(),
                        TeamInvitationStatus.PENDING
                )
        ).thenReturn(3L);

        when(
                repository.countByShop_IdAndStatus(
                        shop.getId(),
                        TeamInvitationStatus.ACCEPTED
                )
        ).thenReturn(4L);

        when(
                repository.countByShop_IdAndStatus(
                        shop.getId(),
                        TeamInvitationStatus.EXPIRED
                )
        ).thenReturn(2L);

        when(
                repository.countByShop_IdAndStatus(
                        shop.getId(),
                        TeamInvitationStatus.DECLINED
                )
        ).thenReturn(1L);

        when(
                repository.countByShop_IdAndStatus(
                        shop.getId(),
                        TeamInvitationStatus.CANCELLED
                )
        ).thenReturn(2L);

        when(
                repository.countByShop_IdAndInvitedRole(
                        shop.getId(),
                        Role.ADMIN
                )
        ).thenReturn(5L);

        when(
                repository.countByShop_IdAndInvitedRole(
                        shop.getId(),
                        Role.STAFF
                )
        ).thenReturn(7L);

        TeamInvitationSummaryResponse response =
                service.getInvitationSummary();

        assertEquals(
                12L,
                response.totalInvitations()
        );

        assertEquals(
                3L,
                response.pendingInvitations()
        );

        assertEquals(
                4L,
                response.acceptedInvitations()
        );

        assertEquals(
                2L,
                response.expiredInvitations()
        );

        assertEquals(
                1L,
                response.declinedInvitations()
        );

        assertEquals(
                2L,
                response.cancelledInvitations()
        );

        assertEquals(
                5L,
                response.adminInvitations()
        );

        assertEquals(
                7L,
                response.staffInvitations()
        );

        verify(expiryService)
                .expireElapsedPendingInvitationsForShop(
                        shop.getId()
                );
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
                "Invited User"
        );
        invitation.setInvitedEmail(
                "invited" + id
                        + "@example.com"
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
                owner
        );
        invitation.setExpiresAt(
                LocalDateTime.now()
                        .plusHours(72)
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