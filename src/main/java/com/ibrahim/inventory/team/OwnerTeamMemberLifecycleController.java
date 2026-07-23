package com.ibrahim.inventory.team;

import com.ibrahim.inventory.team.dto.OwnerTeamMemberActionResponse;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/owner/team/members")
public class OwnerTeamMemberLifecycleController {

    private final OwnerTeamMemberLifecycleService
            ownerTeamMemberLifecycleService;

    public OwnerTeamMemberLifecycleController(
            OwnerTeamMemberLifecycleService ownerTeamMemberLifecycleService
    ) {
        this.ownerTeamMemberLifecycleService =
                ownerTeamMemberLifecycleService;
    }

    /**
     * Activates a newly accepted ADMIN or STAFF account.
     */
    @PostMapping("/{memberId}/activate")
    public ResponseEntity<OwnerTeamMemberActionResponse>
    activateMember(
            @PathVariable
            Long memberId
    ) {
        OwnerTeamMemberActionResponse response =
                ownerTeamMemberLifecycleService
                        .activateMember(memberId);

        return ResponseEntity.ok(response);
    }

    /**
     * Deactivates an ACTIVE or LOCKED ADMIN/STAFF
     * account and revokes existing sessions.
     */
    @PostMapping("/{memberId}/deactivate")
    public ResponseEntity<OwnerTeamMemberActionResponse>
    deactivateMember(
            @PathVariable
            Long memberId
    ) {
        OwnerTeamMemberActionResponse response =
                ownerTeamMemberLifecycleService
                        .deactivateMember(memberId);

        return ResponseEntity.ok(response);
    }

    /**
     * Reactivates an INACTIVE ADMIN or STAFF account.
     *
     * Previously issued tokens remain invalid.
     */
    @PostMapping("/{memberId}/reactivate")
    public ResponseEntity<OwnerTeamMemberActionResponse>
    reactivateMember(
            @PathVariable
            Long memberId
    ) {
        OwnerTeamMemberActionResponse response =
                ownerTeamMemberLifecycleService
                        .reactivateMember(memberId);

        return ResponseEntity.ok(response);
    }
}