package com.ibrahim.inventory.team;

import com.ibrahim.inventory.common.enums.Role;
import com.ibrahim.inventory.common.enums.UserStatus;
import com.ibrahim.inventory.exception.EmailSendException;
import com.ibrahim.inventory.exception.TeamInvitationException;
import com.ibrahim.inventory.team.dto.AdminStaffMemberActionResponse;
import com.ibrahim.inventory.user.AppUser;
import com.ibrahim.inventory.user.AppUserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AdminStaffMemberLifecycleService {

    private static final Logger LOGGER =
            LoggerFactory.getLogger(
                    AdminStaffMemberLifecycleService.class
            );

    private static final Role
            ADMIN_MANAGEABLE_MEMBER_ROLE =
            Role.STAFF;

    private final AppUserRepository
            appUserRepository;

    private final TeamInvitationPermissionService
            permissionService;

    private final TeamInvitationEmailService
            emailService;

    public AdminStaffMemberLifecycleService(
            AppUserRepository appUserRepository,
            TeamInvitationPermissionService permissionService,
            TeamInvitationEmailService emailService
    ) {
        this.appUserRepository =
                appUserRepository;

        this.permissionService =
                permissionService;

        this.emailService =
                emailService;
    }

    /**
     * Activates a newly accepted STAFF account.
     *
     * Only PENDING_ACTIVATION STAFF accounts may
     * transition to ACTIVE.
     */
    @Transactional
    public AdminStaffMemberActionResponse activateMember(
            Long memberId
    ) {
        AppUser member =
                loadAdminManageableStaff(
                        memberId
                );

        UserStatus previousStatus =
                member.getStatus();

        if (previousStatus
                != UserStatus.PENDING_ACTIVATION) {

            throw TeamInvitationException.conflict(
                    "Only a PENDING_ACTIVATION STAFF member can be activated"
            );
        }

        member.setStatus(
                UserStatus.ACTIVE
        );

        clearAuthenticationFailures(
                member
        );

        AppUser savedMember =
                appUserRepository.save(
                        member
                );

        sendActivationNotificationSafely(
                savedMember
        );

        return buildResponse(
                savedMember,
                previousStatus,
                "STAFF member activated successfully."
        );
    }

    /**
     * Deactivates an ACTIVE or LOCKED STAFF account.
     *
     * tokenVersion is incremented so existing access
     * and refresh sessions become invalid.
     */
    @Transactional
    public AdminStaffMemberActionResponse deactivateMember(
            Long memberId
    ) {
        AppUser member =
                loadAdminManageableStaff(
                        memberId
                );

        UserStatus previousStatus =
                member.getStatus();

        if (previousStatus != UserStatus.ACTIVE
                && previousStatus != UserStatus.LOCKED) {

            throw TeamInvitationException.conflict(
                    "Only an ACTIVE or LOCKED STAFF member can be deactivated"
            );
        }

        member.setStatus(
                UserStatus.INACTIVE
        );

        revokeSessions(
                member
        );

        clearAuthenticationFailures(
                member
        );

        AppUser savedMember =
                appUserRepository.save(
                        member
                );

        sendDeactivationNotificationSafely(
                savedMember
        );

        return buildResponse(
                savedMember,
                previousStatus,
                "STAFF member deactivated successfully."
        );
    }

    /**
     * Reactivates an INACTIVE STAFF account.
     *
     * tokenVersion is incremented again so tokens
     * issued before deactivation remain unusable.
     */
    @Transactional
    public AdminStaffMemberActionResponse reactivateMember(
            Long memberId
    ) {
        AppUser member =
                loadAdminManageableStaff(
                        memberId
                );

        UserStatus previousStatus =
                member.getStatus();

        if (previousStatus
                != UserStatus.INACTIVE) {

            throw TeamInvitationException.conflict(
                    "Only an INACTIVE STAFF member can be reactivated"
            );
        }

        member.setStatus(
                UserStatus.ACTIVE
        );

        revokeSessions(
                member
        );

        clearAuthenticationFailures(
                member
        );

        AppUser savedMember =
                appUserRepository.save(
                        member
                );

        sendReactivationNotificationSafely(
                savedMember
        );

        return buildResponse(
                savedMember,
                previousStatus,
                "STAFF member reactivated successfully."
        );
    }

    /**
     * STAFF activation is authoritative.
     *
     * Email delivery is informational and must not
     * reverse the ACTIVE status.
     */
    private void sendActivationNotificationSafely(
            AppUser member
    ) {
        try {
            emailService.sendAccountActivatedEmail(
                    member.getEmail(),
                    member.getName(),
                    member.getRole(),
                    member.getShop().getName()
            );

        } catch (
                EmailSendException
                | IllegalArgumentException exception
        ) {
            logNotificationFailure(
                    member,
                    "activation",
                    exception
            );
        }
    }

    /**
     * STAFF deactivation and session revocation are
     * authoritative.
     *
     * Email delivery must not restore account access.
     */
    private void sendDeactivationNotificationSafely(
            AppUser member
    ) {
        try {
            emailService.sendAccountDeactivatedEmail(
                    member.getEmail(),
                    member.getName(),
                    member.getRole(),
                    member.getShop().getName()
            );

        } catch (
                EmailSendException
                | IllegalArgumentException exception
        ) {
            logNotificationFailure(
                    member,
                    "deactivation",
                    exception
            );
        }
    }

    /**
     * STAFF reactivation is authoritative.
     *
     * Email delivery must not return the account to
     * INACTIVE.
     */
    private void sendReactivationNotificationSafely(
            AppUser member
    ) {
        try {
            emailService.sendAccountReactivatedEmail(
                    member.getEmail(),
                    member.getName(),
                    member.getRole(),
                    member.getShop().getName()
            );

        } catch (
                EmailSendException
                | IllegalArgumentException exception
        ) {
            logNotificationFailure(
                    member,
                    "reactivation",
                    exception
            );
        }
    }

    /**
     * Logs only internal identifiers and lifecycle type.
     *
     * Passwords, tokens, email bodies and invitation
     * links are never logged.
     */
    private void logNotificationFailure(
            AppUser member,
            String lifecycleAction,
            Exception exception
    ) {
        Long shopId =
                member.getShop() == null
                        ? null
                        : member.getShop().getId();

        LOGGER.warn(
                "ADMIN STAFF member {} completed for user ID {} and Shop ID {}, but the notification email could not be delivered",
                lifecycleAction,
                member.getId(),
                shopId,
                exception
        );
    }

    /**
     * Resolves the authenticated ADMIN, loads the target
     * only from that ADMIN's Shop, and validates that
     * the target role is STAFF.
     */
    private AppUser loadAdminManageableStaff(
            Long memberId
    ) {
        validateMemberId(
                memberId
        );

        TeamInvitationPermissionService.ManagerContext
                context =
                permissionService.requireAdmin();

        AppUser member =
                permissionService
                        .findTargetUserInManagerShop(
                                context,
                                memberId
                        );

        permissionService
                .validateAdminTargetMember(
                        context,
                        member
                );

        if (member.getRole()
                != ADMIN_MANAGEABLE_MEMBER_ROLE) {

            throw TeamInvitationException.forbidden(
                    "ADMIN may manage only STAFF users"
            );
        }

        return member;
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

    /**
     * Increments the persisted token version.
     *
     * A null legacy value is treated as zero.
     */
    private void revokeSessions(
            AppUser member
    ) {
        int currentTokenVersion =
                member.getTokenVersion() == null
                        ? 0
                        : member.getTokenVersion();

        member.setTokenVersion(
                currentTokenVersion + 1
        );
    }

    private void clearAuthenticationFailures(
            AppUser member
    ) {
        member.setFailedLoginAttempts(
                0
        );

        member.setLockedUntil(
                null
        );
    }

    private AdminStaffMemberActionResponse
    buildResponse(
            AppUser member,
            UserStatus previousStatus,
            String message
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

        return new AdminStaffMemberActionResponse(
                member.getId(),
                member.getName(),
                member.getEmail(),
                member.getRole(),
                previousStatus,
                member.getStatus(),
                member.getShop().getId(),
                member.getShop().getName(),
                member.getTokenVersion(),
                message
        );
    }
}