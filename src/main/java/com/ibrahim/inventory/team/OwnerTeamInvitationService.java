package com.ibrahim.inventory.team;

import com.ibrahim.inventory.common.enums.Role;
import com.ibrahim.inventory.common.enums.TeamInvitationStatus;
import com.ibrahim.inventory.exception.EmailAlreadyExistsException;
import com.ibrahim.inventory.exception.TeamInvitationException;
import com.ibrahim.inventory.team.dto.CreateTeamInvitationRequest;
import com.ibrahim.inventory.team.dto.TeamInvitationActionResponse;
import com.ibrahim.inventory.team.dto.TeamInvitationResponse;
import com.ibrahim.inventory.team.dto.TeamInvitationSummaryResponse;
import com.ibrahim.inventory.user.AppUserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.time.LocalDateTime;

@Service
public class OwnerTeamInvitationService {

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

    public OwnerTeamInvitationService(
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
     * Creates an ADMIN or STAFF invitation for the
     * authenticated OWNER's Shop.
     */
    @Transactional
    public TeamInvitationActionResponse createInvitation(
            CreateTeamInvitationRequest request
    ) {
        TeamInvitationPermissionService.ManagerContext
                managerContext =
                permissionService.requireOwner();

        TeamInvitationInputNormalizer
                .NormalizedTeamInvitationInput input =
                inputNormalizer.normalizeOwnerRequest(
                        request
                );

        permissionService.validateOwnerInvitedRole(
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
                input.invitedRole()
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

        String successMessage =
                savedInvitation
                        .getInvitedRole()
                        .name()
                        + " invitation sent successfully.";

        return mapper.toActionResponse(
                savedInvitation,
                successMessage
        );
    }

    /**
     * Lists invitations belonging only to the
     * authenticated OWNER's Shop.
     *
     * Supported filters:
     *
     * - no filters
     * - status only
     * - role only
     * - role and status
     */
    @Transactional
    public List<TeamInvitationResponse> getInvitations(
            TeamInvitationStatus status,
            Role role
    ) {
        TeamInvitationPermissionService.ManagerContext
                managerContext =
                permissionService.requireOwner();

        Long shopId =
                managerContext.shop().getId();

        expireElapsedInvitationsForShop(
                shopId
        );

        validateOptionalRoleFilter(
                role
        );

        List<TeamInvitation> invitations;

        if (status == null && role == null) {

            invitations =
                    teamInvitationRepository
                            .findAllByShop_IdOrderByCreatedAtDesc(
                                    shopId
                            );

        } else if (status != null && role == null) {

            invitations =
                    teamInvitationRepository
                            .findAllByShop_IdAndStatusOrderByCreatedAtDesc(
                                    shopId,
                                    status
                            );

        } else if (status == null) {

            invitations =
                    teamInvitationRepository
                            .findAllByShop_IdAndInvitedRoleOrderByCreatedAtDesc(
                                    shopId,
                                    role
                            );

        } else {

            invitations =
                    teamInvitationRepository
                            .findAllByShop_IdAndInvitedRoleAndStatusOrderByCreatedAtDesc(
                                    shopId,
                                    role,
                                    status
                            );
        }

        return invitations.stream()
                .map(mapper::toResponse)
                .toList();
    }

    /**
     * Returns one invitation only when it belongs
     * to the authenticated OWNER's Shop.
     */
    @Transactional
    public TeamInvitationResponse getInvitationById(
            Long invitationId
    ) {
        TeamInvitationPermissionService.ManagerContext
                managerContext =
                permissionService.requireOwner();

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

        permissionService.validateOwnerInvitation(
                managerContext,
                invitation
        );

        return mapper.toResponse(
                invitation
        );
    }

    /**
     * Returns invitation dashboard counts for only
     * the authenticated OWNER's Shop.
     */
    @Transactional
    public TeamInvitationSummaryResponse getInvitationSummary() {

        TeamInvitationPermissionService.ManagerContext
                managerContext =
                permissionService.requireOwner();

        Long shopId =
                managerContext.shop().getId();

        expireElapsedInvitationsForShop(
                shopId
        );

        long totalInvitations =
                teamInvitationRepository
                        .countByShop_Id(
                                shopId
                        );

        long pendingInvitations =
                teamInvitationRepository
                        .countByShop_IdAndStatus(
                                shopId,
                                TeamInvitationStatus.PENDING
                        );

        long acceptedInvitations =
                teamInvitationRepository
                        .countByShop_IdAndStatus(
                                shopId,
                                TeamInvitationStatus.ACCEPTED
                        );

        long expiredInvitations =
                teamInvitationRepository
                        .countByShop_IdAndStatus(
                                shopId,
                                TeamInvitationStatus.EXPIRED
                        );

        long declinedInvitations =
                teamInvitationRepository
                        .countByShop_IdAndStatus(
                                shopId,
                                TeamInvitationStatus.DECLINED
                        );

        long cancelledInvitations =
                teamInvitationRepository
                        .countByShop_IdAndStatus(
                                shopId,
                                TeamInvitationStatus.CANCELLED
                        );

        long adminInvitations =
                teamInvitationRepository
                        .countByShop_IdAndInvitedRole(
                                shopId,
                                Role.ADMIN
                        );

        long staffInvitations =
                teamInvitationRepository
                        .countByShop_IdAndInvitedRole(
                                shopId,
                                Role.STAFF
                        );

        return new TeamInvitationSummaryResponse(
                totalInvitations,
                pendingInvitations,
                acceptedInvitations,
                expiredInvitations,
                declinedInvitations,
                cancelledInvitations,
                adminInvitations,
                staffInvitations
        );
    }

    /**
     * Rotates the secure token and resends a PENDING
     * or EXPIRED invitation belonging to the
     * authenticated OWNER's Shop.
     *
     * Any previous invitation link becomes invalid
     * because its token hash is replaced.
     */
    @Transactional
    public TeamInvitationActionResponse resendInvitation(
            Long invitationId
    ) {
        TeamInvitationPermissionService.ManagerContext
                managerContext =
                permissionService.requireOwner();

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

        /*
         * Convert an elapsed PENDING invitation to EXPIRED
         * before checking resend eligibility.
         */
        if (expiryService.isElapsedPendingInvitation(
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

        permissionService.validateOwnerInvitation(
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

        /*
         * These values must remain empty for a newly
         * renewed PENDING invitation.
         */
        invitation.setAcceptedAt(null);
        invitation.setDeclinedAt(null);
        invitation.setCancelledAt(null);
        invitation.setCreatedUser(null);

        TeamInvitation savedInvitation =
                teamInvitationRepository.save(
                        invitation
                );

        /*
         * Email failure propagates and rolls back
         * the token rotation and status update.
         */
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
                savedInvitation
                        .getInvitedRole()
                        .name()
                        + " invitation resent successfully."
        );
    }

    /**
     * Cancels a non-expired PENDING invitation belonging
     * to the authenticated OWNER's Shop.
     */
    @Transactional
    public TeamInvitationActionResponse cancelInvitation(
            Long invitationId
    ) {
        TeamInvitationPermissionService.ManagerContext
                managerContext =
                permissionService.requireOwner();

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

        /*
         * An elapsed invitation is first persisted as
         * EXPIRED and therefore cannot be cancelled.
         */
        if (expiryService.isElapsedPendingInvitation(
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

        permissionService.validateOwnerInvitation(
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

        /*
         * Replace the usable token hash so the current
         * emailed raw token can no longer resolve.
         *
         * A random generated hash is stored, while the
         * generated raw token is discarded immediately.
         */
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
                "Team invitation cancelled successfully."
        );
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

    private void validateOptionalRoleFilter(
            Role role
    ) {
        if (role == null) {
            return;
        }

        if (role != Role.ADMIN
                && role != Role.STAFF) {

            throw TeamInvitationException.badRequest(
                    "Invitation role filter must be ADMIN or STAFF"
            );
        }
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
}