package com.ibrahim.inventory.team;

import com.ibrahim.inventory.common.enums.Role;
import com.ibrahim.inventory.common.enums.TeamInvitationStatus;
import com.ibrahim.inventory.team.dto.CreateTeamInvitationRequest;
import com.ibrahim.inventory.team.dto.TeamInvitationActionResponse;
import com.ibrahim.inventory.team.dto.TeamInvitationResponse;
import com.ibrahim.inventory.team.dto.TeamInvitationSummaryResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/owner/team")
public class OwnerTeamInvitationController {

    private final OwnerTeamInvitationService
            ownerTeamInvitationService;

    public OwnerTeamInvitationController(
            OwnerTeamInvitationService ownerTeamInvitationService
    ) {
        this.ownerTeamInvitationService =
                ownerTeamInvitationService;
    }

    /**
     * Creates an ADMIN or STAFF invitation for the
     * authenticated OWNER's Shop.
     */
    @PostMapping("/invitations")
    public ResponseEntity<TeamInvitationActionResponse>
    createInvitation(
            @Valid @RequestBody
            CreateTeamInvitationRequest request
    ) {
        TeamInvitationActionResponse response =
                ownerTeamInvitationService
                        .createInvitation(request);

        return new ResponseEntity<>(
                response,
                HttpStatus.CREATED
        );
    }

    /**
     * Lists invitations belonging to the authenticated
     * OWNER's Shop.
     */
    @GetMapping("/invitations")
    public ResponseEntity<List<TeamInvitationResponse>>
    getInvitations(
            @RequestParam(required = false)
            TeamInvitationStatus status,

            @RequestParam(required = false)
            Role role
    ) {
        List<TeamInvitationResponse> responses =
                ownerTeamInvitationService
                        .getInvitations(
                                status,
                                role
                        );

        return ResponseEntity.ok(
                responses
        );
    }

    /**
     * Returns invitation summary counts for the
     * authenticated OWNER's Shop.
     */
    @GetMapping("/invitations/summary")
    public ResponseEntity<TeamInvitationSummaryResponse>
    getInvitationSummary() {

        TeamInvitationSummaryResponse response =
                ownerTeamInvitationService
                        .getInvitationSummary();

        return ResponseEntity.ok(
                response
        );
    }

    /**
     * Returns one invitation only when it belongs to
     * the authenticated OWNER's Shop.
     */
    @GetMapping("/invitations/{invitationId}")
    public ResponseEntity<TeamInvitationResponse>
    getInvitationById(
            @PathVariable
            Long invitationId
    ) {
        TeamInvitationResponse response =
                ownerTeamInvitationService
                        .getInvitationById(
                                invitationId
                        );

        return ResponseEntity.ok(
                response
        );
    }

    /**
     * Rotates the invitation token, extends expiry,
     * and sends a renewed invitation email.
     */
    @PostMapping(
            "/invitations/{invitationId}/resend"
    )
    public ResponseEntity<TeamInvitationActionResponse>
    resendInvitation(
            @PathVariable
            Long invitationId
    ) {
        TeamInvitationActionResponse response =
                ownerTeamInvitationService
                        .resendInvitation(
                                invitationId
                        );

        return ResponseEntity.ok(
                response
        );
    }

    /**
     * Cancels an eligible PENDING invitation and
     * invalidates its current token.
     */
    @PostMapping(
            "/invitations/{invitationId}/cancel"
    )
    public ResponseEntity<TeamInvitationActionResponse>
    cancelInvitation(
            @PathVariable
            Long invitationId
    ) {
        TeamInvitationActionResponse response =
                ownerTeamInvitationService
                        .cancelInvitation(
                                invitationId
                        );

        return ResponseEntity.ok(
                response
        );
    }
}