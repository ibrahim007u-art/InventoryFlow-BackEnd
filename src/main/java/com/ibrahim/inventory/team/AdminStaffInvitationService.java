package com.ibrahim.inventory.team;

import com.ibrahim.inventory.common.enums.Role;
import com.ibrahim.inventory.common.enums.TeamInvitationStatus;
import com.ibrahim.inventory.exception.EmailAlreadyExistsException;
import com.ibrahim.inventory.exception.TeamInvitationException;
import com.ibrahim.inventory.team.dto.CreateAdminStaffInvitationRequest;
import com.ibrahim.inventory.team.dto.TeamInvitationActionResponse;
import com.ibrahim.inventory.team.dto.TeamInvitationResponse;
import com.ibrahim.inventory.team.dto.TeamInvitationSummaryResponse;
import com.ibrahim.inventory.user.AppUserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class AdminStaffInvitationService {

    private static final Role
            ADMIN_MANAGEABLE_INVITATION_ROLE =
            Role.STAFF;

    private final TeamInvitationPermissionService
            permissionService;

    private final TeamInvitationInputNormalizer
            inputNormalizer;

    private final AppUserRepository
            appUserRepository;

    private final TeamInvitationRepository
            teamInvitationRepository;

    private final TeamInvitationTokenService
            tokenService;

    private final TeamInvitationExpiryService
            expiryService;

    private final TeamInvitationEmailService
            emailService;

    private final TeamInvitationMapper
            mapper;

    public AdminStaffInvitationService(
            TeamInvitationPermissionService permissionService,
            TeamInvitationInputNormalizer inputNormalizer,
            AppUserRepository appUserRepository,
            TeamInvitationRepository teamInvitationRepository,
            TeamInvitationTokenService tokenService,
            TeamInvitationExpiryService expiryService,
            TeamInvitationEmailService emailService,
            TeamInvitationMapper mapper
    ) {
        this.permissionService =
                permissionService;

        this.inputNormalizer =
                inputNormalizer;

        this.appUserRepository =
                appUserRepository;

        this.teamInvitationRepository =
                teamInvitationRepository;

        this.tokenService =
                tokenService;

        this.expiryService =
                expiryService;

        this.emailService =
                emailService;

        this.mapper =
                mapper;
    }

    /**
     * Creates a STAFF invitation for the authenticated
     * ADMIN's authoritative Shop.
     *
     * The frontend does not provide a role. The backend
     * always assigns Role.STAFF.
     */
    @Transactional
    public TeamInvitationActionResponse createInvitation(
            CreateAdminStaffInvitationRequest request
    ) {
        validateRequest(
                request
        );

        TeamInvitationPermissionService.ManagerContext
                managerContext =
                permissionService.requireAdmin();

        TeamInvitationInputNormalizer
                .NormalizedTeamInvitationInput input =
                inputNormalizer.normalizeAdminRequest(
                        request.getName(),
                        request.getEmail(),
                        request.getMessage()
                );

        Role invitedRole =
                permissionService.getAdminInvitedRole();

        validateBackendAssignedRole(
                invitedRole,
                input.invitedRole()
        );

        validateEmailAvailability(
                managerContext.shop().getId(),
                input.invitedEmail()
        );

        TeamInvitationTokenService.GeneratedInvitationToken
                generatedToken =
                tokenService.generateToken();

        TeamInvitation invitation =
                new TeamInvitation();

        invitation.setShop(
                managerContext.shop()
        );

        invitation.setInvitedName(
                input.invitedName()
        );

        invitation.setInvitedEmail(
                input.invitedEmail()
        );

        invitation.setInvitedRole(
                ADMIN_MANAGEABLE_INVITATION_ROLE
        );

        invitation.setTokenHash(
                generatedToken.tokenHash()
        );

        invitation.setStatus(
                TeamInvitationStatus.PENDING
        );

        invitation.setInvitedByUser(
                managerContext.manager()
        );

        invitation.setMessage(
                input.message()
        );

        invitation.setExpiresAt(
                generatedToken.expiresAt()
        );

        invitation.setAcceptedAt(null);
        invitation.setDeclinedAt(null);
        invitation.setCancelledAt(null);
        invitation.setCreatedUser(null);

        TeamInvitation savedInvitation =
                teamInvitationRepository.save(
                        invitation
                );

        emailService.sendTeamInvitation(
                savedInvitation.getInvitedEmail(),
                savedInvitation.getInvitedName(),
                savedInvitation.getInvitedRole(),
                savedInvitation.getShop().getName(),
                savedInvitation
                        .getInvitedByUser()
                        .getName(),
                savedInvitation.getMessage(),
                generatedToken.rawToken(),
                tokenService.getExpirationHours()
        );

        return mapper.toActionResponse(
                savedInvitation,
                "STAFF invitation sent successfully."
        );
    }

    /**
     * Lists only STAFF invitations belonging to the
     * authenticated ADMIN's Shop.
     */
    @Transactional
    public List<TeamInvitationResponse> getInvitations(
            TeamInvitationStatus status
    ) {
        TeamInvitationPermissionService.ManagerContext
                managerContext =
                permissionService.requireAdmin();

        Long shopId =
                managerContext.shop().getId();

        expireElapsedInvitationsForShop(
                shopId
        );

        List<TeamInvitation> invitations;

        if (status == null) {
            invitations =
                    teamInvitationRepository
                            .findAllByShop_IdAndInvitedRoleOrderByCreatedAtDesc(
                                    shopId,
                                    ADMIN_MANAGEABLE_INVITATION_ROLE
                            );
        } else {
            invitations =
                    teamInvitationRepository
                            .findAllByShop_IdAndInvitedRoleAndStatusOrderByCreatedAtDesc(
                                    shopId,
                                    ADMIN_MANAGEABLE_INVITATION_ROLE,
                                    status
                            );
        }

        return invitations.stream()
                .map(mapper::toResponse)
                .toList();
    }

    /**
     * Returns one STAFF invitation only when it belongs
     * to the authenticated ADMIN's Shop.
     */
    @Transactional
    public TeamInvitationResponse getInvitationById(
            Long invitationId
    ) {
        TeamInvitationPermissionService.ManagerContext
                managerContext =
                permissionService.requireAdmin();

        validateInvitationId(
                invitationId
        );

        Long shopId =
                managerContext.shop().getId();

        TeamInvitation invitation =
                findInvitationInShop(
                        invitationId,
                        shopId
                );

        if (expiryService
                .isElapsedPendingInvitation(
                        invitation
                )) {

            expiryService.markExpired(
                    invitation.getId()
            );

            invitation =
                    findInvitationInShop(
                            invitationId,
                            shopId
                    );
        }

        permissionService.validateAdminInvitation(
                managerContext,
                invitation
        );

        return mapper.toResponse(
                invitation
        );
    }

    /**
     * Returns STAFF-only invitation counts for the
     * authenticated ADMIN's Shop.
     *
     * adminInvitations is always zero because ADMIN
     * cannot create or manage ADMIN invitations.
     */
    @Transactional
    public TeamInvitationSummaryResponse
    getInvitationSummary() {

        TeamInvitationPermissionService.ManagerContext
                managerContext =
                permissionService.requireAdmin();

        Long shopId =
                managerContext.shop().getId();

        expireElapsedInvitationsForShop(
                shopId
        );

        long totalInvitations =
                countStaffInvitations(
                        shopId
                );

        long pendingInvitations =
                countStaffInvitationsByStatus(
                        shopId,
                        TeamInvitationStatus.PENDING
                );

        long acceptedInvitations =
                countStaffInvitationsByStatus(
                        shopId,
                        TeamInvitationStatus.ACCEPTED
                );

        long expiredInvitations =
                countStaffInvitationsByStatus(
                        shopId,
                        TeamInvitationStatus.EXPIRED
                );

        long declinedInvitations =
                countStaffInvitationsByStatus(
                        shopId,
                        TeamInvitationStatus.DECLINED
                );

        long cancelledInvitations =
                countStaffInvitationsByStatus(
                        shopId,
                        TeamInvitationStatus.CANCELLED
                );

        return new TeamInvitationSummaryResponse(
                totalInvitations,
                pendingInvitations,
                acceptedInvitations,
                expiredInvitations,
                declinedInvitations,
                cancelledInvitations,
                0L,
                totalInvitations
        );
    }

    /**
     * Rotates the token and resends a PENDING or
     * EXPIRED STAFF invitation belonging to the
     * authenticated ADMIN's Shop.
     */
    @Transactional
    public TeamInvitationActionResponse resendInvitation(
            Long invitationId
    ) {
        TeamInvitationPermissionService.ManagerContext
                managerContext =
                permissionService.requireAdmin();

        validateInvitationId(
                invitationId
        );

        Long shopId =
                managerContext.shop().getId();

        TeamInvitation invitation =
                findInvitationInShop(
                        invitationId,
                        shopId
                );

        if (expiryService
                .isElapsedPendingInvitation(
                        invitation
                )) {

            expiryService.markExpired(
                    invitation.getId()
            );

            invitation =
                    findInvitationInShop(
                            invitationId,
                            shopId
                    );
        }

        permissionService.validateAdminInvitation(
                managerContext,
                invitation
        );

        validateResendStatus(
                invitation
        );

        TeamInvitationTokenService.GeneratedInvitationToken
                generatedToken =
                tokenService.generateToken();

        invitation.setTokenHash(
                generatedToken.tokenHash()
        );

        invitation.setExpiresAt(
                generatedToken.expiresAt()
        );

        invitation.setStatus(
                TeamInvitationStatus.PENDING
        );

        invitation.setAcceptedAt(null);
        invitation.setDeclinedAt(null);
        invitation.setCancelledAt(null);
        invitation.setCreatedUser(null);

        TeamInvitation savedInvitation =
                teamInvitationRepository.save(
                        invitation
                );

        emailService.resendTeamInvitation(
                savedInvitation.getInvitedEmail(),
                savedInvitation.getInvitedName(),
                savedInvitation.getInvitedRole(),
                savedInvitation.getShop().getName(),
                savedInvitation
                        .getInvitedByUser()
                        .getName(),
                savedInvitation.getMessage(),
                generatedToken.rawToken(),
                tokenService.getExpirationHours()
        );

        return mapper.toActionResponse(
                savedInvitation,
                "STAFF invitation resent successfully."
        );
    }

    /**
     * Cancels an eligible PENDING STAFF invitation and
     * invalidates the currently emailed token.
     */
    @Transactional
    public TeamInvitationActionResponse cancelInvitation(
            Long invitationId
    ) {
        TeamInvitationPermissionService.ManagerContext
                managerContext =
                permissionService.requireAdmin();

        validateInvitationId(
                invitationId
        );

        Long shopId =
                managerContext.shop().getId();

        TeamInvitation invitation =
                findInvitationInShop(
                        invitationId,
                        shopId
                );

        if (expiryService
                .isElapsedPendingInvitation(
                        invitation
                )) {

            expiryService.markExpired(
                    invitation.getId()
            );

            invitation =
                    findInvitationInShop(
                            invitationId,
                            shopId
                    );
        }

        permissionService.validateAdminInvitation(
                managerContext,
                invitation
        );

        validateCancellationStatus(
                invitation
        );

        invitation.setStatus(
                TeamInvitationStatus.CANCELLED
        );

        invitation.setCancelledAt(
                LocalDateTime.now()
        );

        TeamInvitationTokenService.GeneratedInvitationToken
                invalidationToken =
                tokenService.generateToken();

        invitation.setTokenHash(
                invalidationToken.tokenHash()
        );

        TeamInvitation savedInvitation =
                teamInvitationRepository.save(
                        invitation
                );

        return mapper.toActionResponse(
                savedInvitation,
                "STAFF invitation cancelled successfully."
        );
    }

    private void validateRequest(
            CreateAdminStaffInvitationRequest request
    ) {
        if (request == null) {
            throw TeamInvitationException.badRequest(
                    "STAFF invitation request is required"
            );
        }
    }

    private void validateBackendAssignedRole(
            Role permissionRole,
            Role normalizedRole
    ) {
        if (permissionRole
                != ADMIN_MANAGEABLE_INVITATION_ROLE
                || normalizedRole
                != ADMIN_MANAGEABLE_INVITATION_ROLE) {

            throw TeamInvitationException.forbidden(
                    "ADMIN may invite only STAFF users"
            );
        }
    }

    private void validateEmailAvailability(
            Long shopId,
            String normalizedEmail
    ) {
        if (shopId == null) {
            throw TeamInvitationException.forbidden(
                    "Authenticated Shop context is invalid"
            );
        }

        if (appUserRepository.existsByEmail(
                normalizedEmail
        )) {
            throw new EmailAlreadyExistsException(
                    "Email already exists"
            );
        }

        boolean pendingInvitationExists =
                teamInvitationRepository
                        .existsByShop_IdAndInvitedEmailIgnoreCaseAndStatus(
                                shopId,
                                normalizedEmail,
                                TeamInvitationStatus.PENDING
                        );

        if (pendingInvitationExists) {
            throw TeamInvitationException.conflict(
                    "A pending invitation already exists for this email"
            );
        }
    }

    private TeamInvitation findInvitationInShop(
            Long invitationId,
            Long shopId
    ) {
        return teamInvitationRepository
                .findWithRelationsByIdAndShop_Id(
                        invitationId,
                        shopId
                )
                .orElseThrow(() ->
                        TeamInvitationException.notFound(
                                "Team invitation not found"
                        )
                );
    }

    private void expireElapsedInvitationsForShop(
            Long shopId
    ) {
        if (shopId == null) {
            throw TeamInvitationException.forbidden(
                    "Authenticated Shop context is invalid"
            );
        }

        expiryService
                .expireElapsedPendingInvitationsForShop(
                        shopId
                );
    }

    private long countStaffInvitations(
            Long shopId
    ) {
        return teamInvitationRepository
                .countByShop_IdAndInvitedRole(
                        shopId,
                        ADMIN_MANAGEABLE_INVITATION_ROLE
                );
    }

    private long countStaffInvitationsByStatus(
            Long shopId,
            TeamInvitationStatus status
    ) {
        return teamInvitationRepository
                .countByShop_IdAndInvitedRoleAndStatus(
                        shopId,
                        ADMIN_MANAGEABLE_INVITATION_ROLE,
                        status
                );
    }

    private void validateInvitationId(
            Long invitationId
    ) {
        if (invitationId == null) {
            throw TeamInvitationException.badRequest(
                    "Team invitation ID is required"
            );
        }

        if (invitationId <= 0) {
            throw TeamInvitationException.badRequest(
                    "Team invitation ID must be greater than zero"
            );
        }
    }

    private void validateResendStatus(
            TeamInvitation invitation
    ) {
        TeamInvitationStatus status =
                invitation.getStatus();

        if (status == TeamInvitationStatus.PENDING
                || status == TeamInvitationStatus.EXPIRED) {
            return;
        }

        if (status == TeamInvitationStatus.ACCEPTED) {
            throw TeamInvitationException.conflict(
                    "An accepted invitation cannot be resent"
            );
        }

        if (status == TeamInvitationStatus.DECLINED) {
            throw TeamInvitationException.conflict(
                    "A declined invitation cannot be resent"
            );
        }

        if (status == TeamInvitationStatus.CANCELLED) {
            throw TeamInvitationException.conflict(
                    "A cancelled invitation cannot be resent"
            );
        }

        throw TeamInvitationException.conflict(
                "This invitation cannot be resent"
        );
    }

    private void validateCancellationStatus(
            TeamInvitation invitation
    ) {
        TeamInvitationStatus status =
                invitation.getStatus();

        if (status == TeamInvitationStatus.PENDING) {
            return;
        }

        if (status == TeamInvitationStatus.EXPIRED) {
            throw TeamInvitationException.conflict(
                    "An expired invitation cannot be cancelled"
            );
        }

        if (status == TeamInvitationStatus.ACCEPTED) {
            throw TeamInvitationException.conflict(
                    "An accepted invitation cannot be cancelled"
            );
        }

        if (status == TeamInvitationStatus.DECLINED) {
            throw TeamInvitationException.conflict(
                    "A declined invitation cannot be cancelled"
            );
        }

        if (status == TeamInvitationStatus.CANCELLED) {
            throw TeamInvitationException.conflict(
                    "Team invitation is already cancelled"
            );
        }

        throw TeamInvitationException.conflict(
                "This invitation cannot be cancelled"
        );
    }
}