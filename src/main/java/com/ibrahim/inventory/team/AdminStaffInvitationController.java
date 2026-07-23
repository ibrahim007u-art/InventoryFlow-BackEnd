package com.ibrahim.inventory.team;

import com.ibrahim.inventory.common.enums.TeamInvitationStatus;
import com.ibrahim.inventory.team.dto.CreateAdminStaffInvitationRequest;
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
@RequestMapping("/api/admin/team")
public class AdminStaffInvitationController {

    private final AdminStaffInvitationService
            adminStaffInvitationService;

    public AdminStaffInvitationController(
            AdminStaffInvitationService adminStaffInvitationService
    ) {
        this.adminStaffInvitationService =
                adminStaffInvitationService;
    }

    /**
     * Creates a STAFF invitation for the authenticated
     * ADMIN's authoritative Shop.
     *
     * The request does not accept a role. Role.STAFF
     * is assigned by the backend service.
     */
    @PostMapping("/invitations")
    public ResponseEntity<TeamInvitationActionResponse>
    createInvitation(
            @Valid @RequestBody
            CreateAdminStaffInvitationRequest request
    ) {
        TeamInvitationActionResponse response =
                adminStaffInvitationService
                        .createInvitation(request);

        return new ResponseEntity<>(
                response,
                HttpStatus.CREATED
        );
    }

    /**
     * Lists only STAFF invitations belonging to the
     * authenticated ADMIN's Shop.
     *
     * Optional filter:
     * - status=PENDING
     * - status=ACCEPTED
     * - status=EXPIRED
     * - status=DECLINED
     * - status=CANCELLED
     */
    @GetMapping("/invitations")
    public ResponseEntity<List<TeamInvitationResponse>>
    getInvitations(
            @RequestParam(required = false)
            TeamInvitationStatus status
    ) {
        List<TeamInvitationResponse> responses =
                adminStaffInvitationService
                        .getInvitations(status);

        return ResponseEntity.ok(
                responses
        );
    }

    /**
     * Returns STAFF-only invitation counts for the
     * authenticated ADMIN's Shop.
     */
    @GetMapping("/invitations/summary")
    public ResponseEntity<TeamInvitationSummaryResponse>
    getInvitationSummary() {

        TeamInvitationSummaryResponse response =
                adminStaffInvitationService
                        .getInvitationSummary();

        return ResponseEntity.ok(
                response
        );
    }

    /**
     * Returns one STAFF invitation only when it belongs
     * to the authenticated ADMIN's Shop.
     */
    @GetMapping("/invitations/{invitationId}")
    public ResponseEntity<TeamInvitationResponse>
    getInvitationById(
            @PathVariable
            Long invitationId
    ) {
        TeamInvitationResponse response =
                adminStaffInvitationService
                        .getInvitationById(
                                invitationId
                        );

        return ResponseEntity.ok(
                response
        );
    }

    /**
     * Rotates the secure token and resends an eligible
     * PENDING or EXPIRED STAFF invitation.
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
                adminStaffInvitationService
                        .resendInvitation(
                                invitationId
                        );

        return ResponseEntity.ok(
                response
        );
    }

    /**
     * Cancels an eligible PENDING STAFF invitation and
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
                adminStaffInvitationService
                        .cancelInvitation(
                                invitationId
                        );

        return ResponseEntity.ok(
                response
        );
    }
}