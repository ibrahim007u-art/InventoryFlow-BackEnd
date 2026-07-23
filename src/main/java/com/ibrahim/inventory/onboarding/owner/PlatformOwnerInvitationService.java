package com.ibrahim.inventory.onboarding.owner;

import com.ibrahim.inventory.common.enums.OwnerInvitationStatus;
import com.ibrahim.inventory.common.enums.OwnerOnboardingRequestStatus;
import com.ibrahim.inventory.common.enums.Role;
import com.ibrahim.inventory.common.enums.ShopStatus;
import com.ibrahim.inventory.common.enums.UserStatus;
import com.ibrahim.inventory.email.EmailService;
import com.ibrahim.inventory.entity.Shop;
import com.ibrahim.inventory.exception.OwnerOnboardingException;
import com.ibrahim.inventory.onboarding.owner.dto.OwnerActivationResponse;
import com.ibrahim.inventory.onboarding.owner.dto.OwnerInvitationActionResponse;
import com.ibrahim.inventory.onboarding.owner.dto.OwnerInvitationResponse;
import com.ibrahim.inventory.repository.ShopRepository;
import com.ibrahim.inventory.user.AppUser;
import com.ibrahim.inventory.user.AppUserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ibrahim.inventory.exception.EmailSendException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class PlatformOwnerInvitationService {

    private static final Logger LOGGER =
            LoggerFactory.getLogger(
                    PlatformOwnerInvitationService.class
            );

    private final OwnerInvitationRepository
            ownerInvitationRepository;

    private final OwnerInvitationTokenService
            ownerInvitationTokenService;

    private final OwnerInvitationExpiryService
            ownerInvitationExpiryService;

    private final EmailService emailService;

    private final AppUserRepository appUserRepository;

    private final ShopRepository shopRepository;

    public PlatformOwnerInvitationService(
            OwnerInvitationRepository ownerInvitationRepository,
            OwnerInvitationTokenService ownerInvitationTokenService,
            OwnerInvitationExpiryService ownerInvitationExpiryService,
            EmailService emailService,
            AppUserRepository appUserRepository,
            ShopRepository shopRepository
    ) {
        this.ownerInvitationRepository =
                ownerInvitationRepository;

        this.ownerInvitationTokenService =
                ownerInvitationTokenService;

        this.ownerInvitationExpiryService =
                ownerInvitationExpiryService;

        this.emailService =
                emailService;

        this.appUserRepository =
                appUserRepository;

        this.shopRepository =
                shopRepository;
    }

    /**
     * Lists all owner invitations.
     *
     * When status is null, all invitations are returned.
     * Any elapsed PENDING invitations are first persisted
     * as EXPIRED.
     */
    @Transactional
    public List<OwnerInvitationResponse> getInvitations(
            OwnerInvitationStatus status
    ) {
        expireElapsedPendingInvitations();

        List<OwnerInvitation> invitations;

        if (status == null) {
            invitations =
                    ownerInvitationRepository
                            .findAllByOrderByCreatedAtDesc();
        } else {
            invitations =
                    ownerInvitationRepository
                            .findAllByStatusOrderByCreatedAtDesc(
                                    status
                            );
        }

        return invitations.stream()
                .map(this::toResponse)
                .toList();
    }

    /**
     * Returns one invitation with its Shop,
     * OWNER, request and creator details.
     */
    @Transactional
    public OwnerInvitationResponse getInvitationById(
            Long invitationId
    ) {
        OwnerInvitation invitation =
                findInvitation(invitationId);

        if (isElapsedPendingInvitation(invitation)) {
            ownerInvitationExpiryService.markExpired(
                    invitation.getId()
            );

            invitation =
                    findInvitation(invitationId);
        }

        return toResponse(invitation);
    }

    /**
     * Resends an invitation by rotating the raw token.
     *
     * Allowed statuses:
     * - PENDING
     * - EXPIRED
     *
     * The previous token immediately becomes invalid because
     * its stored hash is replaced.
     */
    @Transactional
    public OwnerInvitationActionResponse resendInvitation(
            Long invitationId
    ) {
        OwnerInvitation invitation =
                findInvitation(invitationId);

        if (isElapsedPendingInvitation(invitation)) {
            ownerInvitationExpiryService.markExpired(
                    invitation.getId()
            );

            invitation =
                    findInvitation(invitationId);
        }

        if (invitation.getStatus()
                != OwnerInvitationStatus.PENDING
                && invitation.getStatus()
                != OwnerInvitationStatus.EXPIRED) {

            throw OwnerOnboardingException.conflict(
                    "Only pending or expired owner invitations can be resent"
            );
        }

        validateProvisioningStateForResend(
                invitation
        );

        OwnerInvitationTokenService.GeneratedInvitationToken
                generatedToken =
                ownerInvitationTokenService.generateToken();

        invitation.setTokenHash(
                generatedToken.tokenHash()
        );

        invitation.setStatus(
                OwnerInvitationStatus.PENDING
        );

        invitation.setExpiresAt(
                generatedToken.expiresAt()
        );

        invitation.setAcceptedAt(null);
        invitation.setDeclinedAt(null);
        invitation.setCancelledAt(null);

        ownerInvitationRepository.save(
                invitation
        );

        /*
         * Current V1 policy:
         * SMTP failure rolls back the token rotation.
         */
        emailService.sendOwnerInvitationEmail(
                invitation.getInvitedEmail(),
                invitation.getOwnerUser().getName(),
                invitation.getShop().getName(),
                generatedToken.rawToken(),
                ownerInvitationTokenService
                        .getExpirationHours()
        );

        return new OwnerInvitationActionResponse(
                invitation.getId(),
                invitation.getInvitedEmail(),
                invitation.getStatus(),
                invitation.getExpiresAt(),
                invitation.getCancelledAt(),
                "Owner invitation resent successfully."
        );
    }

    /**
     * Cancels an invitation that has not yet been accepted.
     */
    @Transactional
    public OwnerInvitationActionResponse cancelInvitation(
            Long invitationId
    ) {
        OwnerInvitation invitation =
                findInvitation(invitationId);

        if (isElapsedPendingInvitation(invitation)) {
            ownerInvitationExpiryService.markExpired(
                    invitation.getId()
            );

            invitation =
                    findInvitation(invitationId);
        }

        if (invitation.getStatus()
                != OwnerInvitationStatus.PENDING) {

            throw OwnerOnboardingException.conflict(
                    "Only pending owner invitations can be cancelled"
            );
        }

        LocalDateTime cancelledAt =
                LocalDateTime.now();

        invitation.setStatus(
                OwnerInvitationStatus.CANCELLED
        );

        invitation.setCancelledAt(
                cancelledAt
        );

        invitation.setAcceptedAt(null);
        invitation.setDeclinedAt(null);

        ownerInvitationRepository.save(
                invitation
        );

        return new OwnerInvitationActionResponse(
                invitation.getId(),
                invitation.getInvitedEmail(),
                invitation.getStatus(),
                invitation.getExpiresAt(),
                invitation.getCancelledAt(),
                "Owner invitation cancelled successfully."
        );
    }

    /**
     * Performs final founder activation.
     *
     * Required state:
     * - request APPROVED
     * - invitation ACCEPTED
     * - OWNER PENDING_ACTIVATION
     * - Shop PENDING_ACTIVATION
     *
     * Result:
     * - OWNER ACTIVE
     * - Shop TRIAL
     */
    @Transactional
    public OwnerActivationResponse activateOwnerAndShop(
            Long invitationId
    ) {
        OwnerInvitation invitation =
                findInvitation(invitationId);

        validateActivationState(
                invitation
        );

        AppUser owner =
                invitation.getOwnerUser();

        Shop shop =
                invitation.getShop();

        LocalDateTime activatedAt =
                LocalDateTime.now();

        owner.setStatus(
                UserStatus.ACTIVE
        );

        owner.setFailedLoginAttempts(0);
        owner.setLockedUntil(null);
        owner.setLastLoginAt(null);

        shop.setStatus(
                ShopStatus.TRIAL
        );

        AppUser savedOwner =
                appUserRepository.save(
                        owner
                );

        Shop savedShop =
                shopRepository.save(
                        shop
                );

        sendOwnerActivationNotificationSafely(
                savedOwner,
                savedShop
        );

        return new OwnerActivationResponse(
                invitation.getId(),
                invitation.getStatus(),
                savedShop.getId(),
                savedShop.getName(),
                savedShop.getStatus(),
                savedOwner.getId(),
                savedOwner.getName(),
                savedOwner.getEmail(),
                savedOwner.getStatus(),
                activatedAt,
                "Shop and OWNER account activated successfully."
        );
    }

    /**
     * OWNER activation is already complete before this
     * informational notification is attempted.
     *
     * SMTP failure must not roll back the activated OWNER
     * account or the Shop TRIAL transition.
     */
    private void sendOwnerActivationNotificationSafely(
            AppUser owner,
            Shop shop
    ) {
        try {
            emailService.sendOwnerActivatedEmail(
                    owner.getEmail(),
                    owner.getName(),
                    shop.getName(),
                    shop.getStatus()
            );

        } catch (
                EmailSendException
                | IllegalArgumentException exception
        ) {
            LOGGER.warn(
                    "OWNER activation completed, but activation email delivery failed for owner user ID {} and Shop ID {}",
                    owner.getId(),
                    shop.getId(),
                    exception
            );
        }
    }

    private OwnerInvitation findInvitation(
            Long invitationId
    ) {
        if (invitationId == null) {
            throw OwnerOnboardingException.badRequest(
                    "Owner invitation ID is required"
            );
        }

        return ownerInvitationRepository
                .findWithRelationsById(
                        invitationId
                )
                .orElseThrow(() ->
                        OwnerOnboardingException.notFound(
                                "Owner invitation not found"
                        )
                );
    }

    private void expireElapsedPendingInvitations() {

        List<OwnerInvitation> pendingInvitations =
                ownerInvitationRepository
                        .findAllByStatusOrderByCreatedAtDesc(
                                OwnerInvitationStatus.PENDING
                        );

        for (OwnerInvitation invitation
                : pendingInvitations) {

            if (isElapsedPendingInvitation(
                    invitation
            )) {
                ownerInvitationExpiryService
                        .markExpired(
                                invitation.getId()
                        );
            }
        }
    }

    private boolean isElapsedPendingInvitation(
            OwnerInvitation invitation
    ) {
        return invitation.getStatus()
                == OwnerInvitationStatus.PENDING
                && (
                invitation.getExpiresAt() == null
                        || !invitation.getExpiresAt()
                        .isAfter(LocalDateTime.now())
        );
    }

    private void validateProvisioningStateForResend(
            OwnerInvitation invitation
    ) {
        OwnerOnboardingRequest request =
                invitation.getOnboardingRequest();

        AppUser owner =
                invitation.getOwnerUser();

        Shop shop =
                invitation.getShop();

        if (request == null
                || request.getStatus()
                != OwnerOnboardingRequestStatus.APPROVED) {

            throw OwnerOnboardingException.conflict(
                    "Onboarding request is not approved"
            );
        }

        if (owner == null
                || owner.getRole() != Role.OWNER
                || owner.getStatus()
                != UserStatus.PENDING_ACTIVATION) {

            throw OwnerOnboardingException.conflict(
                    "OWNER account is not waiting for activation"
            );
        }

        if (shop == null
                || shop.getStatus()
                != ShopStatus.PENDING_ACTIVATION) {

            throw OwnerOnboardingException.conflict(
                    "Shop is not waiting for activation"
            );
        }

        if (owner.getShop() == null
                || !owner.getShop().getId()
                .equals(shop.getId())) {

            throw OwnerOnboardingException.badRequest(
                    "OWNER and Shop relationship is invalid"
            );
        }
    }

    private void validateActivationState(
            OwnerInvitation invitation
    ) {
        OwnerOnboardingRequest request =
                invitation.getOnboardingRequest();

        AppUser owner =
                invitation.getOwnerUser();

        Shop shop =
                invitation.getShop();

        if (request == null
                || request.getStatus()
                != OwnerOnboardingRequestStatus.APPROVED) {

            throw OwnerOnboardingException.conflict(
                    "Onboarding request must be approved before activation"
            );
        }

        if (invitation.getStatus()
                != OwnerInvitationStatus.ACCEPTED) {

            throw OwnerOnboardingException.conflict(
                    "Owner invitation must be accepted before activation"
            );
        }

        if (owner == null
                || owner.getRole() != Role.OWNER) {

            throw OwnerOnboardingException.badRequest(
                    "Invitation is not assigned to a valid OWNER account"
            );
        }

        if (owner.getStatus()
                != UserStatus.PENDING_ACTIVATION) {

            throw OwnerOnboardingException.conflict(
                    "OWNER account is not waiting for activation"
            );
        }

        if (shop == null
                || shop.getStatus()
                != ShopStatus.PENDING_ACTIVATION) {

            throw OwnerOnboardingException.conflict(
                    "Shop is not waiting for activation"
            );
        }

        if (owner.getShop() == null
                || !owner.getShop().getId()
                .equals(shop.getId())) {

            throw OwnerOnboardingException.badRequest(
                    "OWNER and Shop relationship is invalid"
            );
        }
    }

    private OwnerInvitationResponse toResponse(
            OwnerInvitation invitation
    ) {
        OwnerOnboardingRequest request =
                invitation.getOnboardingRequest();

        Shop shop =
                invitation.getShop();

        AppUser owner =
                invitation.getOwnerUser();

        AppUser creator =
                invitation.getCreatedByUser();

        return new OwnerInvitationResponse(
                invitation.getId(),

                request == null
                        ? null
                        : request.getId(),

                request == null
                        ? null
                        : request.getRequestReference(),

                request == null
                        ? null
                        : request.getStatus(),

                shop == null
                        ? null
                        : shop.getId(),

                shop == null
                        ? null
                        : shop.getName(),

                shop == null
                        ? null
                        : shop.getStatus(),

                owner == null
                        ? null
                        : owner.getId(),

                owner == null
                        ? null
                        : owner.getName(),

                owner == null
                        ? invitation.getInvitedEmail()
                        : owner.getEmail(),

                owner == null
                        ? null
                        : owner.getStatus(),

                invitation.getStatus(),
                invitation.getExpiresAt(),
                invitation.getAcceptedAt(),
                invitation.getDeclinedAt(),
                invitation.getCancelledAt(),

                creator == null
                        ? null
                        : creator.getId(),

                creator == null
                        ? null
                        : creator.getName(),

                creator == null
                        ? null
                        : creator.getEmail(),

                invitation.getCreatedAt(),
                invitation.getUpdatedAt()
        );
    }
}