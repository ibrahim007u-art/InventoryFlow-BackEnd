package com.ibrahim.inventory.team;

import com.ibrahim.inventory.common.enums.Role;
import com.ibrahim.inventory.common.enums.UserStatus;
import com.ibrahim.inventory.exception.TeamInvitationException;
import com.ibrahim.inventory.team.dto.AdminStaffMemberResponse;
import com.ibrahim.inventory.user.AppUser;
import com.ibrahim.inventory.user.AppUserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class AdminStaffMemberService {

    private static final Role
            ADMIN_MANAGEABLE_MEMBER_ROLE =
            Role.STAFF;

    private final AppUserRepository
            appUserRepository;

    private final TeamInvitationPermissionService
            permissionService;

    public AdminStaffMemberService(
            AppUserRepository appUserRepository,
            TeamInvitationPermissionService permissionService
    ) {
        this.appUserRepository =
                appUserRepository;

        this.permissionService =
                permissionService;
    }

    /**
     * Lists only STAFF accounts belonging to the
     * authenticated ADMIN's authoritative Shop.
     *
     * Optional filtering is supported by account status.
     * A role filter is deliberately not accepted.
     */
    @Transactional(readOnly = true)
    public List<AdminStaffMemberResponse>
    getMembers(
            UserStatus status
    ) {
        TeamInvitationPermissionService.ManagerContext
                context =
                permissionService.requireAdmin();

        return appUserRepository
                .findAdminManageableStaffMembers(
                        context.shop().getId(),
                        ADMIN_MANAGEABLE_MEMBER_ROLE,
                        status
                )
                .stream()
                .map(this::toResponse)
                .toList();
    }

    /**
     * Returns one STAFF account only when it belongs
     * to the authenticated ADMIN's Shop.
     *
     * An ADMIN, OWNER, PLATFORM_ADMIN or foreign-Shop
     * account will not match the repository query.
     */
    @Transactional(readOnly = true)
    public AdminStaffMemberResponse getMemberById(
            Long memberId
    ) {
        validateMemberId(
                memberId
        );

        TeamInvitationPermissionService.ManagerContext
                context =
                permissionService.requireAdmin();

        AppUser member =
                appUserRepository
                        .findAdminManageableStaffMemberById(
                                memberId,
                                context.shop().getId(),
                                ADMIN_MANAGEABLE_MEMBER_ROLE
                        )
                        .orElseThrow(() ->
                                TeamInvitationException.notFound(
                                        "Team member not found"
                                )
                        );

        permissionService
                .validateAdminTargetMember(
                        context,
                        member
                );

        return toResponse(
                member
        );
    }

    private void validateMemberId(
            Long memberId
    ) {
        if (memberId == null
                || memberId <= 0) {

            throw TeamInvitationException.badRequest(
                    "Team member ID must be greater than zero"
            );
        }
    }

    private AdminStaffMemberResponse toResponse(
            AppUser member
    ) {
        if (member.getRole()
                != ADMIN_MANAGEABLE_MEMBER_ROLE) {

            throw TeamInvitationException.forbidden(
                    "ADMIN may manage only STAFF users"
            );
        }

        if (member.getShop() == null
                || member.getShop().getId() == null) {

            throw TeamInvitationException.badRequest(
                    "Team member Shop relationship is invalid"
            );
        }

        return new AdminStaffMemberResponse(
                member.getId(),
                member.getName(),
                member.getEmail(),
                member.getRole(),
                member.getStatus(),
                member.getShop().getId(),
                member.getShop().getName(),
                member.getTokenVersion(),
                member.getFailedLoginAttempts(),
                member.getLockedUntil(),
                member.getPasswordChangedAt(),
                member.getLastLoginAt(),
                member.getCreatedAt(),
                member.getUpdatedAt()
        );
    }
}