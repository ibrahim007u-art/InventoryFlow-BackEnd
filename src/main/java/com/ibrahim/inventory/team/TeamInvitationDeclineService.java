package com.ibrahim.inventory.team;

import com.ibrahim.inventory.common.enums.TeamInvitationStatus;
import com.ibrahim.inventory.exception.EmailSendException;
import com.ibrahim.inventory.exception.TeamInvitationException;
import com.ibrahim.inventory.team.dto.DeclineTeamInvitationRequest;
import com.ibrahim.inventory.team.dto.TeamInvitationDeclinedResponse;
import com.ibrahim.inventory.user.AppUser;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
public class TeamInvitationDeclineService {

    private static final Logger LOGGER =
            LoggerFactory.getLogger(
                    TeamInvitationDeclineService.class
            );

    private final PublicTeamInvitationService
            publicTeamInvitationService;

    private final TeamInvitationRepository
            teamInvitationRepository;

    private final TeamInvitationTokenService
            tokenService;

    private final TeamInvitationEmailService
            emailService;

    public TeamInvitationDeclineService(
            PublicTeamInvitationService publicTeamInvitationService,
            TeamInvitationRepository teamInvitationRepository,
            TeamInvitationTokenService tokenService,
            TeamInvitationEmailService emailService
    ) {
        this.publicTeamInvitationService =
                publicTeamInvitationService;

        this.teamInvitationRepository =
                teamInvitationRepository;

        this.tokenService =
                tokenService;

        this.emailService =
                emailService;
    }

    /**
     * Declines a valid, unused, non-expired team
     * invitation.
     *
     * No AppUser is created.
     *
     * The stored token hash is replaced so the old
     * invitation link can no longer validate or be
     * accepted.
     */
    @Transactional
    public TeamInvitationDeclinedResponse declineInvitation(
            DeclineTeamInvitationRequest request
    ) {
        validateRequest(
                request
        );

        TeamInvitation invitation =
                publicTeamInvitationService
                        .findInvitationByRawToken(
                                request.getToken()
                        );

        publicTeamInvitationService
                .validateInvitationState(
                        invitation
                );

        publicTeamInvitationService
                .validateInvitationIntegrity(
                        invitation
                );

        if (invitation.getCreatedUser() != null) {
            throw TeamInvitationException.conflict(
                    "Team invitation has already created an account"
            );
        }

        LocalDateTime declinedAt =
                LocalDateTime.now();

        invitation.setStatus(
                TeamInvitationStatus.DECLINED
        );

        invitation.setDeclinedAt(
                declinedAt
        );

        invitation.setAcceptedAt(null);
        invitation.setCancelledAt(null);
        invitation.setCreatedUser(null);

        /*
         * Generate a new random token hash and discard
         * its raw token.
         *
         * This permanently invalidates the token from
         * the existing invitation email.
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

        sendDeclineNotificationSafely(
                savedInvitation
        );

        return new TeamInvitationDeclinedResponse(
                savedInvitation.getId(),
                savedInvitation.getInvitedName(),
                savedInvitation.getInvitedEmail(),
                savedInvitation.getInvitedRole(),
                savedInvitation.getShop().getName(),
                savedInvitation.getStatus(),
                savedInvitation.getDeclinedAt(),
                "Team invitation declined successfully."
        );
    }

    /**
     * The decline decision and token invalidation are
     * authoritative business actions.
     *
     * A temporary SMTP or email-template failure must
     * not return the invitation to PENDING.
     */
    private void sendDeclineNotificationSafely(
            TeamInvitation invitation
    ) {
        AppUser manager =
                invitation.getInvitedByUser();

        if (manager == null) {
            LOGGER.warn(
                    "Team invitation {} was declined, but no inviting manager was associated with the invitation",
                    invitation.getId()
            );

            return;
        }

        try {
            emailService
                    .sendInvitationDeclinedNotification(
                            manager.getEmail(),
                            manager.getName(),
                            invitation.getInvitedName(),
                            invitation.getInvitedEmail(),
                            invitation.getInvitedRole(),
                            invitation.getShop().getName()
                    );

        } catch (
                EmailSendException
                | IllegalArgumentException exception
        ) {
            LOGGER.warn(
                    "Team invitation {} was declined, but the manager notification email could not be delivered to manager user ID {}",
                    invitation.getId(),
                    manager.getId(),
                    exception
            );
        }
    }

    private void validateRequest(
            DeclineTeamInvitationRequest request
    ) {
        if (request == null) {
            throw TeamInvitationException.badRequest(
                    "Team invitation decline request is required"
            );
        }

        if (request.getToken() == null
                || request.getToken().isBlank()) {

            throw TeamInvitationException.badRequest(
                    "Invitation token is required"
            );
        }
    }
}