package com.ibrahim.inventory.team;

import com.ibrahim.inventory.team.dto.AdminStaffMemberActionResponse;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/team/members")
public class AdminStaffMemberLifecycleController {

    private final AdminStaffMemberLifecycleService
            lifecycleService;

    public AdminStaffMemberLifecycleController(
            AdminStaffMemberLifecycleService lifecycleService
    ) {
        this.lifecycleService =
                lifecycleService;
    }

    /**
     * Activates a newly accepted STAFF account.
     */
    @PostMapping("/{memberId}/activate")
    public ResponseEntity<AdminStaffMemberActionResponse>
    activateMember(
            @PathVariable
            Long memberId
    ) {
        AdminStaffMemberActionResponse response =
                lifecycleService
                        .activateMember(
                                memberId
                        );

        return ResponseEntity.ok(
                response
        );
    }

    /**
     * Deactivates an ACTIVE or LOCKED STAFF account
     * and revokes existing sessions.
     */
    @PostMapping("/{memberId}/deactivate")
    public ResponseEntity<AdminStaffMemberActionResponse>
    deactivateMember(
            @PathVariable
            Long memberId
    ) {
        AdminStaffMemberActionResponse response =
                lifecycleService
                        .deactivateMember(
                                memberId
                        );

        return ResponseEntity.ok(
                response
        );
    }

    /**
     * Reactivates an INACTIVE STAFF account.
     *
     * Previously issued sessions remain invalid.
     */
    @PostMapping("/{memberId}/reactivate")
    public ResponseEntity<AdminStaffMemberActionResponse>
    reactivateMember(
            @PathVariable
            Long memberId
    ) {
        AdminStaffMemberActionResponse response =
                lifecycleService
                        .reactivateMember(
                                memberId
                        );

        return ResponseEntity.ok(
                response
        );
    }
}