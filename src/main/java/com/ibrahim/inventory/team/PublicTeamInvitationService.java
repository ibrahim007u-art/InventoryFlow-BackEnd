package com.ibrahim.inventory.team;

import com.ibrahim.inventory.common.enums.Role;
import com.ibrahim.inventory.common.enums.TeamInvitationStatus;
import com.ibrahim.inventory.entity.Shop;
import com.ibrahim.inventory.exception.TeamInvitationException;
import com.ibrahim.inventory.team.dto.PublicTeamInvitationValidationResponse;
import com.ibrahim.inventory.user.AppUser;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PublicTeamInvitationService {

    private static final String INVALID_INVITATION_MESSAGE =
            "Invalid or expired team invitation";

    private final TeamInvitationRepository
            teamInvitationRepository;

    private final TeamInvitationTokenService
            tokenService;

    private final TeamInvitationExpiryService
            expiryService;

    public PublicTeamInvitationService(
            TeamInvitationRepository teamInvitationRepository,
            TeamInvitationTokenService tokenService,
            TeamInvitationExpiryService expiryService
    ) {
        this.teamInvitationRepository =
                teamInvitationRepository;

        this.tokenService =
                tokenService;

        this.expiryService =
                expiryService;
    }

    /**
     * Validates a raw ADMIN/STAFF invitation token before
     * the frontend displays the password-creation form.
     *
     * The raw token is never stored, returned, or logged.
     */
    @Transactional
    public PublicTeamInvitationValidationResponse
    validateInvitation(
            String rawToken
    ) {
        TeamInvitation invitation =
                findInvitationByRawToken(
                        rawToken
                );

        validateInvitationState(
                invitation
        );

        validateInvitationIntegrity(
                invitation
        );

        Shop shop =
                invitation.getShop();

        AppUser invitedByUser =
                invitation.getInvitedByUser();

        return new PublicTeamInvitationValidationResponse(
                true,
                invitation.getId(),
                invitation.getInvitedName(),
                invitation.getInvitedEmail(),
                invitation.getInvitedRole(),
                shop.getName(),
                invitedByUser.getName(),
                invitation.getStatus(),
                invitation.getExpiresAt(),
                "Team invitation is valid."
        );
    }

    /**
     * Shared package-level lookup method for the later
     * acceptance and decline stages.
     */
    TeamInvitation findInvitationByRawToken(
            String rawToken
    ) {
        if (rawToken == null
                || rawToken.isBlank()) {

            throw TeamInvitationException.badRequest(
                    INVALID_INVITATION_MESSAGE
            );
        }

        String tokenHash;

        try {
            tokenHash =
                    tokenService.hashToken(
                            rawToken.trim()
                    );
        } catch (IllegalArgumentException exception) {
            throw TeamInvitationException.badRequest(
                    INVALID_INVITATION_MESSAGE
            );
        }

        return teamInvitationRepository
                .findWithRelationsByTokenHash(
                        tokenHash
                )
                .orElseThrow(() ->
                        TeamInvitationException.badRequest(
                                INVALID_INVITATION_MESSAGE
                        )
                );
    }

    /**
     * Shared package-level state validation for the later
     * acceptance and decline operations.
     */
    void validateInvitationState(
            TeamInvitation invitation
    ) {
        if (invitation == null) {
            throw TeamInvitationException.badRequest(
                    INVALID_INVITATION_MESSAGE
            );
        }

        if (invitation.getStatus()
                != TeamInvitationStatus.PENDING) {

            throw TeamInvitationException.conflict(
                    "Team invitation has already been used or is no longer available"
            );
        }

        if (expiryService.isElapsedPendingInvitation(
                invitation
        )) {
            expiryService.markExpired(
                    invitation.getId()
            );

            throw TeamInvitationException.badRequest(
                    INVALID_INVITATION_MESSAGE
            );
        }
    }

    /**
     * Shared package-level integrity validation for the
     * later acceptance and decline operations.
     */
    void validateInvitationIntegrity(
            TeamInvitation invitation
    ) {
        Shop shop =
                invitation.getShop();

        AppUser invitedByUser =
                invitation.getInvitedByUser();

        if (invitation.getId() == null
                || shop == null
                || shop.getId() == null
                || invitedByUser == null
                || invitedByUser.getId() == null) {

            throw TeamInvitationException.badRequest(
                    "Team invitation data is incomplete"
            );
        }

        if (invitation.getInvitedName() == null
                || invitation.getInvitedName().isBlank()
                || invitation.getInvitedEmail() == null
                || invitation.getInvitedEmail().isBlank()) {

            throw TeamInvitationException.badRequest(
                    "Team invitation identity data is incomplete"
            );
        }

        Role invitedRole =
                invitation.getInvitedRole();

        if (invitedRole != Role.ADMIN
                && invitedRole != Role.STAFF) {

            throw TeamInvitationException.badRequest(
                    "Team invitation role is invalid"
            );
        }

        Role inviterRole =
                invitedByUser.getRole();

        if (inviterRole != Role.OWNER
                && inviterRole != Role.ADMIN) {

            throw TeamInvitationException.badRequest(
                    "Team invitation manager is invalid"
            );
        }

        if (invitedRole == Role.ADMIN
                && inviterRole != Role.OWNER) {

            throw TeamInvitationException.badRequest(
                    "ADMIN invitations must be created by an OWNER"
            );
        }

        if (invitedByUser.getShop() == null
                || invitedByUser.getShop().getId() == null
                || !shop.getId().equals(
                invitedByUser.getShop().getId()
        )) {

            throw TeamInvitationException.badRequest(
                    "Team invitation Shop relationship is invalid"
            );
        }

        if (invitation.getCreatedUser() != null) {
            throw TeamInvitationException.conflict(
                    "Team invitation has already created an account"
            );
        }
    }
}