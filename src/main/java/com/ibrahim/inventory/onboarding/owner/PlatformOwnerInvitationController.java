package com.ibrahim.inventory.onboarding.owner;

import com.ibrahim.inventory.common.enums.OwnerInvitationStatus;
import com.ibrahim.inventory.onboarding.owner.dto.OwnerActivationResponse;
import com.ibrahim.inventory.onboarding.owner.dto.OwnerInvitationActionResponse;
import com.ibrahim.inventory.onboarding.owner.dto.OwnerInvitationResponse;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping(
        "/api/platform/owner-invitations"
)
public class PlatformOwnerInvitationController {

    private final PlatformOwnerInvitationService
            platformOwnerInvitationService;

    public PlatformOwnerInvitationController(
            PlatformOwnerInvitationService
                    platformOwnerInvitationService
    ) {
        this.platformOwnerInvitationService =
                platformOwnerInvitationService;
    }

    /**
     * Lists invitations.
     *
     * Optional filters:
     * ?status=PENDING
     * ?status=ACCEPTED
     * ?status=EXPIRED
     * ?status=CANCELLED
     * ?status=DECLINED
     */
    @GetMapping
    public ResponseEntity<List<OwnerInvitationResponse>>
    getInvitations(
            @RequestParam(required = false)
            OwnerInvitationStatus status
    ) {
        return ResponseEntity.ok(
                platformOwnerInvitationService
                        .getInvitations(status)
        );
    }

    /**
     * Returns one invitation.
     */
    @GetMapping("/{invitationId}")
    public ResponseEntity<OwnerInvitationResponse>
    getInvitationById(
            @PathVariable Long invitationId
    ) {
        return ResponseEntity.ok(
                platformOwnerInvitationService
                        .getInvitationById(
                                invitationId
                        )
        );
    }

    /**
     * Rotates the token and sends a new invitation email.
     */
    @PostMapping("/{invitationId}/resend")
    public ResponseEntity<OwnerInvitationActionResponse>
    resendInvitation(
            @PathVariable Long invitationId
    ) {
        return ResponseEntity.ok(
                platformOwnerInvitationService
                        .resendInvitation(
                                invitationId
                        )
        );
    }

    /**
     * Cancels a pending invitation.
     */
    @PostMapping("/{invitationId}/cancel")
    public ResponseEntity<OwnerInvitationActionResponse>
    cancelInvitation(
            @PathVariable Long invitationId
    ) {
        return ResponseEntity.ok(
                platformOwnerInvitationService
                        .cancelInvitation(
                                invitationId
                        )
        );
    }

    /**
     * Final activation after owner password setup.
     */
    @PostMapping("/{invitationId}/activate")
    public ResponseEntity<OwnerActivationResponse>
    activateOwnerAndShop(
            @PathVariable Long invitationId
    ) {
        return ResponseEntity.ok(
                platformOwnerInvitationService
                        .activateOwnerAndShop(
                                invitationId
                        )
        );
    }
}