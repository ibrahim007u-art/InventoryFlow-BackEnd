package com.ibrahim.inventory.team;

import com.ibrahim.inventory.common.enums.UserStatus;
import com.ibrahim.inventory.exception.EmailSendException;
import com.ibrahim.inventory.exception.TeamInvitationException;
import com.ibrahim.inventory.team.dto.OwnerTeamMemberActionResponse;
import com.ibrahim.inventory.user.AppUser;
import com.ibrahim.inventory.user.AppUserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class OwnerTeamMemberLifecycleService {

    private static final Logger LOGGER =
            LoggerFactory.getLogger(
                    OwnerTeamMemberLifecycleService.class
            );

    private final AppUserRepository
            appUserRepository;

    private final TeamInvitationPermissionService
            permissionService;

    private final TeamInvitationEmailService
            emailService;

    public OwnerTeamMemberLifecycleService(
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
     * Activates a newly accepted ADMIN or STAFF account.
     *
     * Only PENDING_ACTIVATION accounts may use this
     * transition.
     */
    @Transactional
    public OwnerTeamMemberActionResponse activateMember(
            Long memberId
    ) {
        AppUser member =
                loadOwnerManageableMember(
                        memberId
                );

        UserStatus previousStatus =
                member.getStatus();

        if (previousStatus
                != UserStatus.PENDING_ACTIVATION) {

            throw TeamInvitationException.conflict(
                    "Only a PENDING_ACTIVATION team member can be activated"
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
                "Team member activated successfully."
        );
    }

    /**
     * Deactivates an ACTIVE or LOCKED ADMIN/STAFF
     * account.
     *
     * tokenVersion is incremented so previously issued
     * JWT access and refresh sessions become invalid.
     */
    @Transactional
    public OwnerTeamMemberActionResponse deactivateMember(
            Long memberId
    ) {
        AppUser member =
                loadOwnerManageableMember(
                        memberId
                );

        UserStatus previousStatus =
                member.getStatus();

        if (previousStatus != UserStatus.ACTIVE
                && previousStatus != UserStatus.LOCKED) {

            throw TeamInvitationException.conflict(
                    "Only an ACTIVE or LOCKED team member can be deactivated"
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
                "Team member deactivated successfully."
        );
    }

    /**
     * Reactivates an INACTIVE ADMIN or STAFF account.
     *
     * tokenVersion is incremented again so stale tokens
     * issued before deactivation remain unusable.
     */
    @Transactional
    public OwnerTeamMemberActionResponse reactivateMember(
            Long memberId
    ) {
        AppUser member =
                loadOwnerManageableMember(
                        memberId
                );

        UserStatus previousStatus =
                member.getStatus();

        if (previousStatus
                != UserStatus.INACTIVE) {

            throw TeamInvitationException.conflict(
                    "Only an INACTIVE team member can be reactivated"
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
                "Team member reactivated successfully."
        );
    }

    /**
     * Account activation is authoritative.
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
     * Account deactivation and session revocation are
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
     * Account reactivation is authoritative.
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
                "OWNER team member {} completed for user ID {} and Shop ID {}, but the notification email could not be delivered",
                lifecycleAction,
                member.getId(),
                shopId,
                exception
        );
    }

    /**
     * Resolves the authenticated OWNER, loads the target
     * only from that OWNER's Shop, and validates that the
     * target role is ADMIN or STAFF.
     */
    private AppUser loadOwnerManageableMember(
            Long memberId
    ) {
        validateMemberId(
                memberId
        );

        TeamInvitationPermissionService.ManagerContext
                context =
                permissionService.requireOwner();

        AppUser member =
                permissionService
                        .findTargetUserInManagerShop(
                                context,
                                memberId
                        );

        permissionService
                .validateOwnerTargetMember(
                        context,
                        member
                );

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
     * Null is treated as zero for defensive
     * compatibility with legacy rows.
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

    private OwnerTeamMemberActionResponse
    buildResponse(
            AppUser member,
            UserStatus previousStatus,
            String message
    ) {
        if (member.getShop() == null
                || member.getShop().getId() == null) {

            throw TeamInvitationException.badRequest(
                    "Team member Shop relationship is invalid"
            );
        }

        return new OwnerTeamMemberActionResponse(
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