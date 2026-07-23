package com.ibrahim.inventory.onboarding.owner;

import com.ibrahim.inventory.common.enums.OwnerInvitationStatus;
import com.ibrahim.inventory.common.enums.Role;
import com.ibrahim.inventory.common.enums.ShopStatus;
import com.ibrahim.inventory.common.enums.UserStatus;
import com.ibrahim.inventory.entity.Shop;
import com.ibrahim.inventory.exception.OwnerOnboardingException;
import com.ibrahim.inventory.onboarding.owner.dto.AcceptOwnerInvitationRequest;
import com.ibrahim.inventory.onboarding.owner.dto.OwnerInvitationAcceptedResponse;
import com.ibrahim.inventory.onboarding.owner.dto.OwnerInvitationValidationResponse;
import com.ibrahim.inventory.user.AppUser;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
public class OwnerInvitationAcceptanceService {

    private final OwnerInvitationRepository
            ownerInvitationRepository;

    private final OwnerInvitationTokenService
            ownerInvitationTokenService;

    private final PasswordEncoder passwordEncoder;

    private final OwnerInvitationExpiryService
            ownerInvitationExpiryService;

    public OwnerInvitationAcceptanceService(
            OwnerInvitationRepository ownerInvitationRepository,
            OwnerInvitationTokenService ownerInvitationTokenService,
            PasswordEncoder passwordEncoder, OwnerInvitationExpiryService ownerInvitationExpiryService
    ) {
        this.ownerInvitationRepository =
                ownerInvitationRepository;

        this.ownerInvitationTokenService =
                ownerInvitationTokenService;

        this.passwordEncoder =
                passwordEncoder;
        this.ownerInvitationExpiryService = ownerInvitationExpiryService;
    }

    /**
     * Validates the invitation before the frontend
     * displays the password-setup form.
     */
    @Transactional
    public OwnerInvitationValidationResponse
    validateInvitation(
            String rawToken
    ) {
        OwnerInvitation invitation =
                findInvitation(rawToken);

        validateInvitationState(
                invitation
        );

        AppUser owner =
                invitation.getOwnerUser();

        Shop shop =
                invitation.getShop();

        validateOwnerAndShop(
                owner,
                shop
        );

        return new OwnerInvitationValidationResponse(
                true,
                owner.getName(),
                owner.getEmail(),
                shop.getName(),
                invitation.getExpiresAt(),
                "Owner invitation is valid."
        );
    }

    /**
     * Creates the real OWNER password and consumes
     * the one-time invitation.
     */
    @Transactional
    public OwnerInvitationAcceptedResponse
    acceptInvitation(
            AcceptOwnerInvitationRequest request
    ) {
        OwnerInvitation invitation =
                findInvitation(
                        request.getToken()
                );

        validateInvitationState(
                invitation
        );

        AppUser owner =
                invitation.getOwnerUser();

        Shop shop =
                invitation.getShop();

        validateOwnerAndShop(
                owner,
                shop
        );

        validatePasswordConfirmation(
                request.getNewPassword(),
                request.getConfirmNewPassword()
        );

        /*
         * The current password is a random bootstrap value,
         * but this check still prevents accidental reuse.
         */
        if (passwordEncoder.matches(
                request.getNewPassword(),
                owner.getPassword()
        )) {
            throw OwnerOnboardingException.badRequest(
                    "New password must be different from the current password"
            );
        }

        LocalDateTime acceptedAt =
                LocalDateTime.now();

        owner.setPassword(
                passwordEncoder.encode(
                        request.getNewPassword()
                )
        );

        owner.setPasswordChangedAt(
                acceptedAt
        );

        owner.setFailedLoginAttempts(0);
        owner.setLockedUntil(null);
        owner.setLastLoginAt(null);

        /*
         * Invalidate any token that could theoretically
         * have been issued before this password setup.
         */
        Integer currentTokenVersion =
                owner.getTokenVersion() == null
                        ? 0
                        : owner.getTokenVersion();

        owner.setTokenVersion(
                currentTokenVersion + 1
        );

        /*
         * Do not activate the account here.
         *
         * Final activation is controlled by PLATFORM_ADMIN
         * in Pack F.
         */
        owner.setStatus(
                UserStatus.PENDING_ACTIVATION
        );

        invitation.setStatus(
                OwnerInvitationStatus.ACCEPTED
        );

        invitation.setAcceptedAt(
                acceptedAt
        );

        invitation.setDeclinedAt(null);
        invitation.setCancelledAt(null);

        ownerInvitationRepository.save(
                invitation
        );

        /*
         * ownerUser is managed by JPA because it was loaded
         * through the invitation relationship.
         *
         * Transaction commit will persist its changes.
         */
        return new OwnerInvitationAcceptedResponse(
                owner.getName(),
                owner.getEmail(),
                shop.getName(),
                invitation.getStatus(),
                owner.getStatus(),
                shop.getStatus(),
                invitation.getAcceptedAt(),
                "Owner account password created successfully. Your Shop is waiting for final activation."
        );
    }

    private OwnerInvitation findInvitation(
            String rawToken
    ) {
        if (rawToken == null
                || rawToken.isBlank()) {

            throw OwnerOnboardingException.badRequest(
                    "Invalid or expired owner invitation"
            );
        }

        String tokenHash =
                ownerInvitationTokenService
                        .hashToken(
                                rawToken.trim()
                        );

        return ownerInvitationRepository
                .findWithRelationsByTokenHash(
                        tokenHash
                )
                .orElseThrow(() ->
                        OwnerOnboardingException.badRequest(
                                "Invalid or expired owner invitation"
                        )
                );
    }

    private void validateInvitationState(
            OwnerInvitation invitation
    ) {
        if (invitation.getStatus()
                != OwnerInvitationStatus.PENDING) {

            throw OwnerOnboardingException.conflict(
                    "Owner invitation has already been used or is no longer available"
            );
        }

        LocalDateTime now =
                LocalDateTime.now();

        if (invitation.getExpiresAt() == null
                || !invitation.getExpiresAt()
                .isAfter(now)) {

            ownerInvitationExpiryService.markExpired(
                    invitation.getId()
            );

            throw OwnerOnboardingException.badRequest(
                    "Invalid or expired owner invitation"
            );
        }
    }

    private void validateOwnerAndShop(
            AppUser owner,
            Shop shop
    ) {
        if (owner == null
                || shop == null) {

            throw OwnerOnboardingException.badRequest(
                    "Owner invitation data is incomplete"
            );
        }

        if (owner.getRole()
                != Role.OWNER) {

            throw OwnerOnboardingException.badRequest(
                    "Invitation is not assigned to an OWNER account"
            );
        }

        if (owner.getStatus()
                != UserStatus.PENDING_ACTIVATION) {

            throw OwnerOnboardingException.conflict(
                    "Owner account is not waiting for activation"
            );
        }

        if (shop.getStatus()
                != ShopStatus.PENDING_ACTIVATION) {

            throw OwnerOnboardingException.conflict(
                    "Shop is not waiting for activation"
            );
        }

        if (owner.getShop() == null
                || !owner.getShop().getId()
                .equals(shop.getId())) {

            throw OwnerOnboardingException.badRequest(
                    "Owner and Shop invitation relationship is invalid"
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
            throw OwnerOnboardingException.badRequest(
                    "New password and confirm password do not match"
            );
        }
    }
}