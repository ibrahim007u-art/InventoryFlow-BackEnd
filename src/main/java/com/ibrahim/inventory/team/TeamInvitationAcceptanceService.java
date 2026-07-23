package com.ibrahim.inventory.team;

import com.ibrahim.inventory.common.enums.TeamInvitationStatus;
import com.ibrahim.inventory.common.enums.UserStatus;
import com.ibrahim.inventory.entity.Shop;
import com.ibrahim.inventory.exception.EmailAlreadyExistsException;
import com.ibrahim.inventory.exception.EmailSendException;
import com.ibrahim.inventory.exception.TeamInvitationException;
import com.ibrahim.inventory.team.dto.AcceptTeamInvitationRequest;
import com.ibrahim.inventory.team.dto.TeamInvitationAcceptedResponse;
import com.ibrahim.inventory.user.AppUser;
import com.ibrahim.inventory.user.AppUserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Locale;

@Service
public class TeamInvitationAcceptanceService {

    private static final Logger LOGGER =
            LoggerFactory.getLogger(
                    TeamInvitationAcceptanceService.class
            );

    private final PublicTeamInvitationService
            publicTeamInvitationService;

    private final TeamInvitationRepository
            teamInvitationRepository;

    private final AppUserRepository
            appUserRepository;

    private final PasswordEncoder
            passwordEncoder;

    private final TeamInvitationEmailService
            emailService;

    public TeamInvitationAcceptanceService(
            PublicTeamInvitationService publicTeamInvitationService,
            TeamInvitationRepository teamInvitationRepository,
            AppUserRepository appUserRepository,
            PasswordEncoder passwordEncoder,
            TeamInvitationEmailService emailService
    ) {
        this.publicTeamInvitationService =
                publicTeamInvitationService;

        this.teamInvitationRepository =
                teamInvitationRepository;

        this.appUserRepository =
                appUserRepository;

        this.passwordEncoder =
                passwordEncoder;

        this.emailService =
                emailService;
    }

    /**
     * Creates an ADMIN or STAFF account from a valid,
     * single-use team invitation.
     *
     * The account remains PENDING_ACTIVATION until an
     * authorized OWNER or ADMIN activates it.
     */
    @Transactional
    public TeamInvitationAcceptedResponse acceptInvitation(
            AcceptTeamInvitationRequest request
    ) {
        validateRequest(
                request
        );

        TeamInvitation invitation =
                publicTeamInvitationService
                        .findInvitationByRawToken(
                                request.getToken()
                        );

        publicTeamInvitationService
                .validateInvitationState(
                        invitation
                );

        publicTeamInvitationService
                .validateInvitationIntegrity(
                        invitation
                );

        validatePasswordConfirmation(
                request.getNewPassword(),
                request.getConfirmNewPassword()
        );

        String normalizedEmail =
                invitation.getInvitedEmail()
                        .trim()
                        .toLowerCase(
                                Locale.ROOT
                        );

        if (appUserRepository.existsByEmail(
                normalizedEmail
        )) {
            throw new EmailAlreadyExistsException(
                    "Email already exists"
            );
        }

        Shop shop =
                invitation.getShop();

        AppUser invitedByUser =
                invitation.getInvitedByUser();

        LocalDateTime acceptedAt =
                LocalDateTime.now();

        AppUser user =
                new AppUser();

        user.setName(
                invitation.getInvitedName()
                        .trim()
        );

        user.setEmail(
                normalizedEmail
        );

        user.setPassword(
                passwordEncoder.encode(
                        request.getNewPassword()
                )
        );

        user.setRole(
                invitation.getInvitedRole()
        );

        user.setStatus(
                UserStatus.PENDING_ACTIVATION
        );

        user.setShop(
                shop
        );

        user.setTokenVersion(
                0
        );

        user.setFailedLoginAttempts(
                0
        );

        user.setLockedUntil(
                null
        );

        user.setPasswordChangedAt(
                acceptedAt
        );

        user.setLastLoginAt(
                null
        );

        AppUser savedUser =
                appUserRepository.save(
                        user
                );

        invitation.setStatus(
                TeamInvitationStatus.ACCEPTED
        );

        invitation.setAcceptedAt(
                acceptedAt
        );

        invitation.setDeclinedAt(
                null
        );

        invitation.setCancelledAt(
                null
        );

        invitation.setCreatedUser(
                savedUser
        );

        TeamInvitation savedInvitation =
                teamInvitationRepository.save(
                        invitation
                );

        sendAcceptanceNotificationSafely(
                savedInvitation,
                savedUser,
                invitedByUser,
                shop
        );

        return new TeamInvitationAcceptedResponse(
                savedInvitation.getId(),
                savedUser.getId(),
                savedUser.getName(),
                savedUser.getEmail(),
                savedUser.getRole(),
                savedUser.getStatus(),
                shop.getId(),
                shop.getName(),
                savedInvitation.getStatus(),
                savedInvitation.getAcceptedAt(),
                "Invitation accepted successfully. Your account is waiting for activation."
        );
    }

    /**
     * Invitation acceptance and account creation are
     * authoritative business actions.
     *
     * The manager notification is informational.
     * SMTP or email-template failure must not remove
     * the created account or return the invitation
     * to PENDING.
     */
    private void sendAcceptanceNotificationSafely(
            TeamInvitation invitation,
            AppUser acceptedUser,
            AppUser invitedByUser,
            Shop shop
    ) {
        if (invitedByUser == null) {
            LOGGER.warn(
                    "Team invitation {} was accepted, but no inviting manager was associated with the invitation",
                    invitation.getId()
            );

            return;
        }

        try {
            emailService
                    .sendInvitationAcceptedNotification(
                            invitedByUser.getEmail(),
                            invitedByUser.getName(),
                            acceptedUser.getName(),
                            acceptedUser.getEmail(),
                            acceptedUser.getRole(),
                            shop.getName()
                    );

        } catch (
                EmailSendException
                | IllegalArgumentException exception
        ) {
            LOGGER.warn(
                    "Team invitation {} was accepted and user ID {} was created, but the manager notification could not be delivered to manager user ID {}",
                    invitation.getId(),
                    acceptedUser.getId(),
                    invitedByUser.getId(),
                    exception
            );
        }
    }

    private void validateRequest(
            AcceptTeamInvitationRequest request
    ) {
        if (request == null) {
            throw TeamInvitationException.badRequest(
                    "Team invitation acceptance request is required"
            );
        }

        if (request.getToken() == null
                || request.getToken().isBlank()) {

            throw TeamInvitationException.badRequest(
                    "Invitation token is required"
            );
        }

        if (request.getNewPassword() == null
                || request.getNewPassword().isBlank()) {

            throw TeamInvitationException.badRequest(
                    "New password is required"
            );
        }

        if (request.getConfirmNewPassword() == null
                || request.getConfirmNewPassword()
                .isBlank()) {

            throw TeamInvitationException.badRequest(
                    "Password confirmation is required"
            );
        }
    }

    private void validatePasswordConfirmation(
            String newPassword,
            String confirmNewPassword
    ) {
        if (!newPassword.equals(
                confirmNewPassword
        )) {
            throw TeamInvitationException.badRequest(
                    "New password and confirmation do not match"
            );
        }
    }
}