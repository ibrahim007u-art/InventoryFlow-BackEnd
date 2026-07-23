package com.ibrahim.inventory.team;

import com.ibrahim.inventory.common.enums.TeamInvitationStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class TeamInvitationExpiryService {

    private final TeamInvitationRepository
            teamInvitationRepository;

    public TeamInvitationExpiryService(
            TeamInvitationRepository teamInvitationRepository
    ) {
        this.teamInvitationRepository =
                teamInvitationRepository;
    }

    /**
     * Persists one invitation as EXPIRED in an
     * independent transaction.
     *
     * REQUIRES_NEW is important when a public token
     * validation method:
     *
     * 1. Detects an expired invitation.
     * 2. Marks it EXPIRED.
     * 3. Throws an invalid/expired-token exception.
     *
     * The EXPIRED update remains committed even when the
     * caller's transaction rolls back because of that
     * exception.
     */
    @Transactional(
            propagation = Propagation.REQUIRES_NEW
    )
    public boolean markExpired(
            Long invitationId
    ) {
        if (invitationId == null) {
            return false;
        }

        TeamInvitation invitation =
                teamInvitationRepository
                        .findById(
                                invitationId
                        )
                        .orElse(null);

        if (invitation == null) {
            return false;
        }

        if (invitation.getStatus()
                != TeamInvitationStatus.PENDING) {

            return false;
        }

        LocalDateTime currentTime =
                LocalDateTime.now();

        if (invitation.getExpiresAt() != null
                && invitation.getExpiresAt()
                .isAfter(currentTime)) {

            return false;
        }

        invitation.setStatus(
                TeamInvitationStatus.EXPIRED
        );

        teamInvitationRepository.save(
                invitation
        );

        return true;
    }

    /**
     * Finds every elapsed PENDING invitation and
     * persists it as EXPIRED.
     *
     * This method will later run before invitation-list
     * and invitation-detail responses are returned.
     */
    @Transactional
    public int expireElapsedPendingInvitations() {

        LocalDateTime currentTime =
                LocalDateTime.now();

        List<TeamInvitation> expiredInvitations =
                teamInvitationRepository
                        .findAllByStatusAndExpiresAtLessThanEqualOrderByExpiresAtAsc(
                                TeamInvitationStatus.PENDING,
                                currentTime
                        );

        if (expiredInvitations.isEmpty()) {
            return 0;
        }

        for (TeamInvitation invitation
                : expiredInvitations) {

            invitation.setStatus(
                    TeamInvitationStatus.EXPIRED
            );
        }

        teamInvitationRepository.saveAll(
                expiredInvitations
        );

        return expiredInvitations.size();
    }

    /**
     * Reusable lifecycle check used by future services.
     */
    public boolean isElapsedPendingInvitation(
            TeamInvitation invitation
    ) {
        if (invitation == null) {
            return false;
        }

        return invitation.getStatus()
                == TeamInvitationStatus.PENDING
                && (
                invitation.getExpiresAt() == null
                        || !invitation.getExpiresAt()
                        .isAfter(
                                LocalDateTime.now()
                        )
        );
    }
    /**
     * Persists elapsed PENDING invitations as EXPIRED
     * only inside the supplied Shop.
     *
     * This prevents an OWNER request from modifying
     * another tenant's invitation records.
     */
    @Transactional
    public int expireElapsedPendingInvitationsForShop(
            Long shopId
    ) {
        if (shopId == null) {
            return 0;
        }

        LocalDateTime currentTime =
                LocalDateTime.now();

        List<TeamInvitation> expiredInvitations =
                teamInvitationRepository
                        .findAllByShop_IdAndStatusAndExpiresAtLessThanEqualOrderByExpiresAtAsc(
                                shopId,
                                TeamInvitationStatus.PENDING,
                                currentTime
                        );

        if (expiredInvitations.isEmpty()) {
            return 0;
        }

        for (TeamInvitation invitation
                : expiredInvitations) {

            invitation.setStatus(
                    TeamInvitationStatus.EXPIRED
            );
        }

        teamInvitationRepository.saveAll(
                expiredInvitations
        );

        return expiredInvitations.size();
    }



}