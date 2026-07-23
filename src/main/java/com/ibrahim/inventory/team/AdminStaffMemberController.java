package com.ibrahim.inventory.team;

import com.ibrahim.inventory.common.enums.UserStatus;
import com.ibrahim.inventory.team.dto.AdminStaffMemberResponse;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/admin/team/members")
public class AdminStaffMemberController {

    private final AdminStaffMemberService
            adminStaffMemberService;

    public AdminStaffMemberController(
            AdminStaffMemberService adminStaffMemberService
    ) {
        this.adminStaffMemberService =
                adminStaffMemberService;
    }

    /**
     * Lists only STAFF accounts belonging to the
     * authenticated ADMIN's authoritative Shop.
     *
     * Optional status values:
     * - PENDING_ACTIVATION
     * - ACTIVE
     * - INACTIVE
     * - LOCKED
     */
    @GetMapping
    public ResponseEntity<List<AdminStaffMemberResponse>>
    getMembers(
            @RequestParam(required = false)
            UserStatus status
    ) {
        List<AdminStaffMemberResponse> responses =
                adminStaffMemberService
                        .getMembers(status);

        return ResponseEntity.ok(
                responses
        );
    }

    /**
     * Returns one STAFF account only when that user
     * belongs to the authenticated ADMIN's Shop.
     */
    @GetMapping("/{memberId}")
    public ResponseEntity<AdminStaffMemberResponse>
    getMemberById(
            @PathVariable
            Long memberId
    ) {
        AdminStaffMemberResponse response =
                adminStaffMemberService
                        .getMemberById(
                                memberId
                        );

        return ResponseEntity.ok(
                response
        );
    }
}