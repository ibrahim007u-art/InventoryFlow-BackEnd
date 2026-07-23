package com.ibrahim.inventory.team;

import com.ibrahim.inventory.common.enums.Role;
import com.ibrahim.inventory.common.enums.UserStatus;
import com.ibrahim.inventory.exception.TeamInvitationException;
import com.ibrahim.inventory.team.dto.OwnerTeamMemberResponse;
import com.ibrahim.inventory.user.AppUser;
import com.ibrahim.inventory.user.AppUserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class OwnerTeamMemberService {

    private static final List<Role>
            OWNER_MANAGEABLE_ROLES =
            List.of(
                    Role.ADMIN,
                    Role.STAFF
            );

    private final AppUserRepository
            appUserRepository;

    private final TeamInvitationPermissionService
            permissionService;

    public OwnerTeamMemberService(
            AppUserRepository appUserRepository,
            TeamInvitationPermissionService permissionService
    ) {
        this.appUserRepository =
                appUserRepository;

        this.permissionService =
                permissionService;
    }

    /**
     * Lists ADMIN and STAFF accounts belonging only to
     * the authenticated OWNER's Shop.
     */
    @Transactional(readOnly = true)
    public List<OwnerTeamMemberResponse>
    getMembers(
            Role role,
            UserStatus status
    ) {
        TeamInvitationPermissionService.ManagerContext
                context =
                permissionService.requireOwner();

        validateRoleFilter(
                role
        );

        return appUserRepository
                .findOwnerManageableMembers(
                        context.shop().getId(),
                        OWNER_MANAGEABLE_ROLES,
                        role,
                        status
                )
                .stream()
                .map(this::toResponse)
                .toList();
    }

    /**
     * Returns one ADMIN or STAFF account only when it
     * belongs to the authenticated OWNER's Shop.
     */
    @Transactional(readOnly = true)
    public OwnerTeamMemberResponse getMemberById(
            Long memberId
    ) {
        validateMemberId(
                memberId
        );

        TeamInvitationPermissionService.ManagerContext
                context =
                permissionService.requireOwner();

        AppUser member =
                appUserRepository
                        .findOwnerManageableMemberById(
                                memberId,
                                context.shop().getId(),
                                OWNER_MANAGEABLE_ROLES
                        )
                        .orElseThrow(() ->
                                TeamInvitationException.notFound(
                                        "Team member not found"
                                )
                        );

        permissionService
                .validateOwnerTargetMember(
                        context,
                        member
                );

        return toResponse(
                member
        );
    }

    private void validateRoleFilter(
            Role role
    ) {
        if (role == null) {
            return;
        }

        if (role != Role.ADMIN
                && role != Role.STAFF) {

            throw TeamInvitationException.badRequest(
                    "OWNER can filter only ADMIN or STAFF members"
            );
        }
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

    private OwnerTeamMemberResponse toResponse(
            AppUser member
    ) {
        if (member.getShop() == null
                || member.getShop().getId() == null) {

            throw TeamInvitationException.badRequest(
                    "Team member Shop relationship is invalid"
            );
        }

        return new OwnerTeamMemberResponse(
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