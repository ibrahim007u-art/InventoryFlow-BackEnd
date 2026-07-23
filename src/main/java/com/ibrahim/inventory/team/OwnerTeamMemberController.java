package com.ibrahim.inventory.team;

import com.ibrahim.inventory.common.enums.Role;
import com.ibrahim.inventory.common.enums.UserStatus;
import com.ibrahim.inventory.team.dto.OwnerTeamMemberResponse;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/owner/team/members")
public class OwnerTeamMemberController {

    private final OwnerTeamMemberService
            ownerTeamMemberService;

    public OwnerTeamMemberController(
            OwnerTeamMemberService ownerTeamMemberService
    ) {
        this.ownerTeamMemberService =
                ownerTeamMemberService;
    }

    /**
     * Lists ADMIN and STAFF accounts belonging to the
     * authenticated OWNER's authoritative Shop.
     *
     * Optional filters:
     * - role=ADMIN or STAFF
     * - status=PENDING_ACTIVATION, ACTIVE,
     *   INACTIVE or LOCKED
     */
    @GetMapping
    public ResponseEntity<List<OwnerTeamMemberResponse>>
    getMembers(
            @RequestParam(required = false)
            Role role,

            @RequestParam(required = false)
            UserStatus status
    ) {
        List<OwnerTeamMemberResponse> responses =
                ownerTeamMemberService
                        .getMembers(
                                role,
                                status
                        );

        return ResponseEntity.ok(
                responses
        );
    }

    /**
     * Returns one ADMIN or STAFF member only when the
     * account belongs to the authenticated OWNER's Shop.
     */
    @GetMapping("/{memberId}")
    public ResponseEntity<OwnerTeamMemberResponse>
    getMemberById(
            @PathVariable
            Long memberId
    ) {
        OwnerTeamMemberResponse response =
                ownerTeamMemberService
                        .getMemberById(
                                memberId
                        );

        return ResponseEntity.ok(
                response
        );
    }
}