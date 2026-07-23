package com.ibrahim.inventory.team;

import com.ibrahim.inventory.common.enums.Role;
import com.ibrahim.inventory.entity.Shop;
import com.ibrahim.inventory.exception.TeamInvitationException;
import com.ibrahim.inventory.security.service.AuthenticationPolicyService;
import com.ibrahim.inventory.user.AppUser;
import com.ibrahim.inventory.user.AppUserRepository;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

@Service
public class TeamInvitationPermissionService {

    private final AppUserRepository
            appUserRepository;

    private final AuthenticationPolicyService
            authenticationPolicyService;

    public TeamInvitationPermissionService(
            AppUserRepository appUserRepository,
            AuthenticationPolicyService authenticationPolicyService
    ) {
        this.appUserRepository =
                appUserRepository;

        this.authenticationPolicyService =
                authenticationPolicyService;
    }

    /**
     * Resolves the currently authenticated OWNER.
     *
     * The returned context contains the authoritative
     * Shop for every OWNER team operation.
     */
    public ManagerContext requireOwner() {

        AppUser authenticatedUser =
                loadAuthenticatedUser();

        authenticationPolicyService
                .validateUserAndShop(
                        authenticatedUser
                );

        if (authenticatedUser.getRole()
                != Role.OWNER) {

            throw TeamInvitationException.forbidden(
                    "Only an OWNER can perform this operation"
            );
        }

        return buildManagerContext(
                authenticatedUser
        );
    }

    /**
     * Resolves the currently authenticated ADMIN.
     *
     * The returned context contains the authoritative
     * Shop for every ADMIN staff operation.
     */
    public ManagerContext requireAdmin() {

        AppUser authenticatedUser =
                loadAuthenticatedUser();

        authenticationPolicyService
                .validateUserAndShop(
                        authenticatedUser
                );

        if (authenticatedUser.getRole()
                != Role.ADMIN) {

            throw TeamInvitationException.forbidden(
                    "Only an ADMIN can perform this operation"
            );
        }

        return buildManagerContext(
                authenticatedUser
        );
    }

    /**
     * Resolves an authenticated OWNER or ADMIN.
     *
     * This will support shared invitation-list,
     * resend, cancel and detail logic.
     */
    public ManagerContext
    requireOwnerOrAdmin() {

        AppUser authenticatedUser =
                loadAuthenticatedUser();

        authenticationPolicyService
                .validateUserAndShop(
                        authenticatedUser
                );

        Role role =
                authenticatedUser.getRole();

        if (role != Role.OWNER
                && role != Role.ADMIN) {

            throw TeamInvitationException.forbidden(
                    "Only an OWNER or ADMIN can manage Shop team members"
            );
        }

        return buildManagerContext(
                authenticatedUser
        );
    }

    /**
     * OWNER may invite ADMIN or STAFF.
     */
    public void validateOwnerInvitedRole(
            Role invitedRole
    ) {
        if (invitedRole == null) {
            throw TeamInvitationException.badRequest(
                    "Invited role is required"
            );
        }

        if (invitedRole != Role.ADMIN
                && invitedRole != Role.STAFF) {

            throw TeamInvitationException.badRequest(
                    "OWNER may invite only ADMIN or STAFF users"
            );
        }
    }

    /**
     * ADMIN invitation role is always STAFF.
     *
     * Future ADMIN endpoints should not accept a role
     * from the frontend. They will call this method or
     * directly use Role.STAFF.
     */
    public Role getAdminInvitedRole() {
        return Role.STAFF;
    }

    /**
     * Validates an OWNER's target team member.
     *
     * OWNER may manage ADMIN or STAFF users only.
     */
    public void validateOwnerTargetMember(
            ManagerContext managerContext,
            AppUser targetUser
    ) {
        validateManagerContext(
                managerContext
        );

        validateTargetUser(
                targetUser
        );

        validateSameShop(
                managerContext.shop(),
                targetUser.getShop()
        );

        preventSelfManagement(
                managerContext.manager(),
                targetUser
        );

        Role targetRole =
                targetUser.getRole();

        if (targetRole != Role.ADMIN
                && targetRole != Role.STAFF) {

            throw TeamInvitationException.forbidden(
                    "OWNER may manage only ADMIN or STAFF users"
            );
        }
    }

    /**
     * Validates an ADMIN's target team member.
     *
     * ADMIN may manage STAFF users only.
     */
    public void validateAdminTargetMember(
            ManagerContext managerContext,
            AppUser targetUser
    ) {
        validateManagerContext(
                managerContext
        );

        validateTargetUser(
                targetUser
        );

        validateSameShop(
                managerContext.shop(),
                targetUser.getShop()
        );

        preventSelfManagement(
                managerContext.manager(),
                targetUser
        );

        if (targetUser.getRole()
                != Role.STAFF) {

            throw TeamInvitationException.forbidden(
                    "ADMIN may manage only STAFF users"
            );
        }
    }

    /**
     * Validates that an invitation belongs to the
     * authenticated manager's Shop.
     */
    public void validateInvitationShop(
            ManagerContext managerContext,
            TeamInvitation invitation
    ) {
        validateManagerContext(
                managerContext
        );

        if (invitation == null) {
            throw TeamInvitationException.notFound(
                    "Team invitation not found"
            );
        }

        validateSameShop(
                managerContext.shop(),
                invitation.getShop()
        );
    }

    /**
     * OWNER may manage ADMIN or STAFF invitations.
     */
    public void validateOwnerInvitation(
            ManagerContext managerContext,
            TeamInvitation invitation
    ) {
        validateInvitationShop(
                managerContext,
                invitation
        );

        Role invitedRole =
                invitation.getInvitedRole();

        if (invitedRole != Role.ADMIN
                && invitedRole != Role.STAFF) {

            throw TeamInvitationException.forbidden(
                    "OWNER may manage only ADMIN or STAFF invitations"
            );
        }
    }

    /**
     * ADMIN may manage STAFF invitations only.
     */
    public void validateAdminInvitation(
            ManagerContext managerContext,
            TeamInvitation invitation
    ) {
        validateInvitationShop(
                managerContext,
                invitation
        );

        if (invitation.getInvitedRole()
                != Role.STAFF) {

            throw TeamInvitationException.forbidden(
                    "ADMIN may manage only STAFF invitations"
            );
        }
    }

    /**
     * Loads a team member only from the authenticated
     * manager's Shop.
     *
     * Returning not-found instead of exposing a
     * cross-Shop user prevents tenant information leakage.
     */
    public AppUser findTargetUserInManagerShop(
            ManagerContext managerContext,
            Long targetUserId
    ) {
        validateManagerContext(
                managerContext
        );

        if (targetUserId == null) {
            throw TeamInvitationException.badRequest(
                    "Team member ID is required"
            );
        }

        return appUserRepository
                .findWithShopByIdAndShop_Id(
                        targetUserId,
                        managerContext.shop().getId()
                )
                .orElseThrow(() ->
                        TeamInvitationException.notFound(
                                "Team member not found"
                        )
                );
    }

    private AppUser loadAuthenticatedUser() {

        Authentication authentication =
                SecurityContextHolder
                        .getContext()
                        .getAuthentication();

        if (authentication == null
                || !authentication
                .isAuthenticated()
                || authentication.getName() == null
                || authentication.getName()
                .isBlank()) {

            throw TeamInvitationException.forbidden(
                    "Authentication is required"
            );
        }

        String normalizedEmail =
                authentication.getName()
                        .trim()
                        .toLowerCase();

        return appUserRepository
                .findWithShopByEmail(
                        normalizedEmail
                )
                .orElseThrow(() ->
                        TeamInvitationException.forbidden(
                                "Authenticated user could not be resolved"
                        )
                );
    }

    private ManagerContext buildManagerContext(
            AppUser authenticatedUser
    ) {
        Shop shop =
                authenticatedUser.getShop();

        if (shop == null
                || shop.getId() == null) {

            throw TeamInvitationException.forbidden(
                    "Authenticated user is not assigned to a valid Shop"
            );
        }

        return new ManagerContext(
                authenticatedUser,
                shop
        );
    }

    private void validateManagerContext(
            ManagerContext managerContext
    ) {
        if (managerContext == null
                || managerContext.manager() == null
                || managerContext.shop() == null
                || managerContext.shop().getId() == null) {

            throw TeamInvitationException.forbidden(
                    "Authenticated Shop context is invalid"
            );
        }
    }

    private void validateTargetUser(
            AppUser targetUser
    ) {
        if (targetUser == null
                || targetUser.getId() == null) {

            throw TeamInvitationException.notFound(
                    "Team member not found"
            );
        }

        if (targetUser.getShop() == null
                || targetUser.getShop()
                .getId() == null) {

            throw TeamInvitationException.forbidden(
                    "Target user is not assigned to a valid Shop"
            );
        }
    }

    private void validateSameShop(
            Shop authenticatedShop,
            Shop targetShop
    ) {
        if (authenticatedShop == null
                || authenticatedShop.getId() == null
                || targetShop == null
                || targetShop.getId() == null
                || !authenticatedShop.getId()
                .equals(targetShop.getId())) {

            throw TeamInvitationException.notFound(
                    "Requested team resource was not found"
            );
        }
    }

    private void preventSelfManagement(
            AppUser manager,
            AppUser targetUser
    ) {
        if (manager.getId() != null
                && manager.getId()
                .equals(targetUser.getId())) {

            throw TeamInvitationException.conflict(
                    "You cannot manage your own account through team management"
            );
        }
    }

    /**
     * Immutable authenticated manager and Shop context.
     *
     * Future services will receive this object instead of
     * repeatedly trusting request-supplied Shop IDs.
     */
    public record ManagerContext(
            AppUser manager,
            Shop shop
    ) {
    }
}