package com.ibrahim.inventory.onboarding.owner;

import com.ibrahim.inventory.common.enums.OwnerInvitationStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class OwnerInvitationExpiryService {

    private final OwnerInvitationRepository
            ownerInvitationRepository;

    public OwnerInvitationExpiryService(
            OwnerInvitationRepository ownerInvitationRepository
    ) {
        this.ownerInvitationRepository =
                ownerInvitationRepository;
    }

    /**
     * Stores EXPIRED status in an independent transaction.
     *
     * The status remains committed even when the calling
     * validation method later throws an exception.
     */
    @Transactional(
            propagation = Propagation.REQUIRES_NEW
    )
    public void markExpired(
            Long invitationId
    ) {
        if (invitationId == null) {
            return;
        }

        OwnerInvitation invitation =
                ownerInvitationRepository
                        .findById(invitationId)
                        .orElse(null);

        if (invitation == null) {
            return;
        }

        if (invitation.getStatus()
                == OwnerInvitationStatus.PENDING) {

            invitation.setStatus(
                    OwnerInvitationStatus.EXPIRED
            );

            ownerInvitationRepository.save(
                    invitation
            );
        }
    }
}