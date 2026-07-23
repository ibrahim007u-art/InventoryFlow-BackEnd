package com.ibrahim.inventory.team;

import com.ibrahim.inventory.team.dto.AcceptTeamInvitationRequest;
import com.ibrahim.inventory.team.dto.DeclineTeamInvitationRequest;
import com.ibrahim.inventory.team.dto.PublicTeamInvitationValidationResponse;
import com.ibrahim.inventory.team.dto.TeamInvitationAcceptedResponse;
import com.ibrahim.inventory.team.dto.TeamInvitationDeclinedResponse;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/public/team-invitations")
public class PublicTeamInvitationController {

    private final PublicTeamInvitationService
            publicTeamInvitationService;

    private final TeamInvitationAcceptanceService
            teamInvitationAcceptanceService;

    private final TeamInvitationDeclineService
            teamInvitationDeclineService;

    public PublicTeamInvitationController(
            PublicTeamInvitationService publicTeamInvitationService,
            TeamInvitationAcceptanceService teamInvitationAcceptanceService,
            TeamInvitationDeclineService teamInvitationDeclineService
    ) {
        this.publicTeamInvitationService =
                publicTeamInvitationService;

        this.teamInvitationAcceptanceService =
                teamInvitationAcceptanceService;

        this.teamInvitationDeclineService =
                teamInvitationDeclineService;
    }

    @GetMapping("/validate")
    public ResponseEntity<PublicTeamInvitationValidationResponse>
    validateInvitation(
            @RequestParam
            String token
    ) {
        PublicTeamInvitationValidationResponse response =
                publicTeamInvitationService
                        .validateInvitation(token);

        return ResponseEntity.ok(
                response
        );
    }

    @PostMapping("/accept")
    public ResponseEntity<TeamInvitationAcceptedResponse>
    acceptInvitation(
            @Valid @RequestBody
            AcceptTeamInvitationRequest request
    ) {
        TeamInvitationAcceptedResponse response =
                teamInvitationAcceptanceService
                        .acceptInvitation(request);

        return ResponseEntity.ok(
                response
        );
    }

    @PostMapping("/decline")
    public ResponseEntity<TeamInvitationDeclinedResponse>
    declineInvitation(
            @Valid @RequestBody
            DeclineTeamInvitationRequest request
    ) {
        TeamInvitationDeclinedResponse response =
                teamInvitationDeclineService
                        .declineInvitation(request);

        return ResponseEntity.ok(
                response
        );
    }
}