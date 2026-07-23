package com.ibrahim.inventory.onboarding.owner;

import com.ibrahim.inventory.common.enums.OwnerInvitationStatus;
import com.ibrahim.inventory.common.enums.OwnerOnboardingRequestStatus;
import com.ibrahim.inventory.common.enums.Role;
import com.ibrahim.inventory.common.enums.ShopStatus;
import com.ibrahim.inventory.common.enums.UserStatus;
import com.ibrahim.inventory.email.EmailService;
import com.ibrahim.inventory.entity.Shop;
import com.ibrahim.inventory.exception.OwnerOnboardingException;
import com.ibrahim.inventory.onboarding.owner.dto.OwnerOnboardingApprovalResponse;
import com.ibrahim.inventory.onboarding.owner.dto.OwnerOnboardingRequestResponse;
import com.ibrahim.inventory.repository.ShopRepository;
import com.ibrahim.inventory.user.AppUser;
import com.ibrahim.inventory.user.AppUserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.List;
import com.ibrahim.inventory.exception.EmailSendException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;


@Service
public class PlatformOwnerOnboardingService {

    private static final Logger LOGGER =
            LoggerFactory.getLogger(
                    PlatformOwnerOnboardingService.class
            );

    private final OwnerOnboardingRequestRepository
            ownerOnboardingRequestRepository;

    private final OwnerInvitationRepository
            ownerInvitationRepository;

    private final ShopRepository shopRepository;

    private final AppUserRepository appUserRepository;

    private final OwnerInvitationTokenService
            ownerInvitationTokenService;

    private final PasswordEncoder passwordEncoder;

    private final EmailService emailService;

    private final SecureRandom secureRandom =
            new SecureRandom();

    public PlatformOwnerOnboardingService(
            OwnerOnboardingRequestRepository
                    ownerOnboardingRequestRepository,
            OwnerInvitationRepository
                    ownerInvitationRepository,
            ShopRepository shopRepository,
            AppUserRepository appUserRepository,
            OwnerInvitationTokenService
                    ownerInvitationTokenService,
            PasswordEncoder passwordEncoder,
            EmailService emailService
    ) {
        this.ownerOnboardingRequestRepository =
                ownerOnboardingRequestRepository;

        this.ownerInvitationRepository =
                ownerInvitationRepository;

        this.shopRepository =
                shopRepository;

        this.appUserRepository =
                appUserRepository;

        this.ownerInvitationTokenService =
                ownerInvitationTokenService;

        this.passwordEncoder =
                passwordEncoder;

        this.emailService =
                emailService;
    }

    /**
     * Lists all onboarding requests.
     *
     * When status is null, every request is returned.
     */
    @Transactional(readOnly = true)
    public List<OwnerOnboardingRequestResponse>
    getRequests(
            OwnerOnboardingRequestStatus status
    ) {
        List<OwnerOnboardingRequest> requests;

        if (status == null) {
            requests =
                    ownerOnboardingRequestRepository
                            .findAllByOrderByCreatedAtDesc();
        } else {
            requests =
                    ownerOnboardingRequestRepository
                            .findAllByStatusOrderByCreatedAtDesc(
                                    status
                            );
        }

        return requests.stream()
                .map(this::toRequestResponse)
                .toList();
    }

    /**
     * Returns one request with reviewer information.
     */
    @Transactional(readOnly = true)
    public OwnerOnboardingRequestResponse
    getRequestById(
            Long requestId
    ) {
        OwnerOnboardingRequest request =
                findRequest(requestId);

        return toRequestResponse(request);
    }

    /**
     * Approves one pending onboarding request.
     *
     * Approval creates:
     * - PENDING_ACTIVATION Shop
     * - PENDING_ACTIVATION OWNER
     * - PENDING OwnerInvitation
     *
     * The OWNER cannot log in until invitation acceptance
     * and final platform activation are completed.
     */
    @Transactional
    public OwnerOnboardingApprovalResponse approveRequest(
            Long requestId,
            String reviewerEmail
    ) {
        OwnerOnboardingRequest request =
                findRequest(requestId);

        AppUser reviewer =
                findPlatformAdmin(reviewerEmail);

        validatePendingRequest(request);

        validateApprovalAvailability(request);

        if (ownerInvitationRepository
                .existsByOnboardingRequest_Id(
                        request.getId()
                )) {
            throw OwnerOnboardingException.conflict(
                    "An owner invitation already exists for this request"
            );
        }

        LocalDateTime reviewedAt =
                LocalDateTime.now();

        /*
         * 1. Create the Shop.
         */
        Shop shop =
                new Shop();

        shop.setName(
                request.getShopName()
        );

        shop.setStatus(
                ShopStatus.PENDING_ACTIVATION
        );

        shop =
                shopRepository.save(shop);

        /*
         * 2. Create the pending OWNER account.
         *
         * A random unusable BCrypt password is stored because
         * app_users.password is NOT NULL.
         *
         * The owner does not know this password and cannot
         * authenticate while status is PENDING_ACTIVATION.
         */
        AppUser ownerUser =
                new AppUser();

        ownerUser.setName(
                request.getOwnerName()
        );

        ownerUser.setEmail(
                request.getOwnerEmail()
                        .trim()
                        .toLowerCase()
        );

        ownerUser.setPassword(
                passwordEncoder.encode(
                        generateUnusablePassword()
                )
        );

        ownerUser.setRole(
                Role.OWNER
        );

        ownerUser.setStatus(
                UserStatus.PENDING_ACTIVATION
        );

        ownerUser.setShop(shop);

        ownerUser.setTokenVersion(0);
        ownerUser.setFailedLoginAttempts(0);
        ownerUser.setLockedUntil(null);
        ownerUser.setPasswordChangedAt(null);
        ownerUser.setLastLoginAt(null);

        ownerUser =
                appUserRepository.save(ownerUser);

        /*
         * 3. Generate the raw token and its stored hash.
         */
        OwnerInvitationTokenService.GeneratedInvitationToken
                generatedToken =
                ownerInvitationTokenService
                        .generateToken();

        /*
         * 4. Create the invitation.
         */
        OwnerInvitation invitation =
                new OwnerInvitation();

        invitation.setOnboardingRequest(
                request
        );

        invitation.setShop(
                shop
        );

        invitation.setOwnerUser(
                ownerUser
        );

        invitation.setInvitedEmail(
                ownerUser.getEmail()
        );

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

        invitation.setCreatedByUser(
                reviewer
        );

        invitation =
                ownerInvitationRepository.save(
                        invitation
                );

        /*
         * 5. Mark the registration request approved.
         */
        request.setStatus(
                OwnerOnboardingRequestStatus.APPROVED
        );

        request.setReviewedByUser(
                reviewer
        );

        request.setReviewedAt(
                reviewedAt
        );

        request.setRejectionReason(null);

        ownerOnboardingRequestRepository.save(
                request
        );

        /*
         * OWNER invitation transaction policy
         *
         * If SMTP delivery fails, EmailSendException escapes
         * this method and the database transaction rolls back.
         *
         * Therefore, approval cannot remain half-completed.
         */
        emailService.sendOwnerInvitationEmail(
                ownerUser.getEmail(),
                ownerUser.getName(),
                shop.getName(),
                generatedToken.rawToken(),
                ownerInvitationTokenService
                        .getExpirationHours()
        );

        return new OwnerOnboardingApprovalResponse(
                request.getId(),
                request.getRequestReference(),
                request.getStatus(),
                shop.getId(),
                shop.getName(),
                shop.getStatus(),
                ownerUser.getId(),
                ownerUser.getName(),
                ownerUser.getEmail(),
                ownerUser.getStatus(),
                invitation.getId(),
                invitation.getStatus(),
                invitation.getExpiresAt(),
                "Owner onboarding request approved and invitation sent successfully."
        );
    }

    /**
     * Rejects one pending request.
     *
     * No Shop, AppUser, or OwnerInvitation is created.
     */
    @Transactional
    public OwnerOnboardingRequestResponse rejectRequest(
            Long requestId,
            String rejectionReason,
            String reviewerEmail
    ) {
        OwnerOnboardingRequest request =
                findRequest(requestId);

        AppUser reviewer =
                findPlatformAdmin(reviewerEmail);

        validatePendingRequest(request);

        String normalizedReason =
                normalizeRejectionReason(
                        rejectionReason
                );

        request.setStatus(
                OwnerOnboardingRequestStatus.REJECTED
        );

        request.setReviewedByUser(
                reviewer
        );

        request.setReviewedAt(
                LocalDateTime.now()
        );

        request.setRejectionReason(
                normalizedReason
        );

        ownerOnboardingRequestRepository.save(
                request
        );

        sendRejectionNotificationSafely(
                request,
                normalizedReason
        );

        return toRequestResponse(request);
    }

    /**
     * The PLATFORM_ADMIN review decision is authoritative.
     *
     * A temporary email failure must not reverse a completed
     * rejection or return the request to PENDING.
     */
    private void sendRejectionNotificationSafely(
            OwnerOnboardingRequest request,
            String rejectionReason
    ) {
        try {
            emailService
                    .sendOwnerOnboardingRejectionEmail(
                            request.getOwnerEmail(),
                            request.getOwnerName(),
                            request.getShopName(),
                            request.getRequestReference(),
                            rejectionReason
                    );

        } catch (
                EmailSendException
                | IllegalArgumentException exception
        ) {
            LOGGER.warn(
                    "Owner onboarding request {} was rejected, but the rejection notification email could not be delivered",
                    request.getRequestReference(),
                    exception
            );
        }
    }

    private OwnerOnboardingRequest findRequest(
            Long requestId
    ) {
        if (requestId == null) {
            throw OwnerOnboardingException.badRequest(
                    "Onboarding request ID is required"
            );
        }

        return ownerOnboardingRequestRepository
                .findWithReviewerById(requestId)
                .orElseThrow(() ->
                        OwnerOnboardingException.notFound(
                                "Owner onboarding request not found"
                        )
                );
    }

    private AppUser findPlatformAdmin(
            String reviewerEmail
    ) {
        if (reviewerEmail == null
                || reviewerEmail.isBlank()) {

            throw OwnerOnboardingException.forbidden(
                    "Authenticated PLATFORM_ADMIN is required"
            );
        }

        AppUser reviewer =
                appUserRepository
                        .findByEmail(
                                reviewerEmail
                                        .trim()
                                        .toLowerCase()
                        )
                        .orElseThrow(() ->
                                OwnerOnboardingException
                                        .forbidden(
                                                "Authenticated PLATFORM_ADMIN account was not found"
                                        )
                        );

        if (reviewer.getRole()
                != Role.PLATFORM_ADMIN) {

            throw OwnerOnboardingException.forbidden(
                    "Only PLATFORM_ADMIN can review owner onboarding requests"
            );
        }

        if (reviewer.getStatus()
                != UserStatus.ACTIVE) {

            throw OwnerOnboardingException.forbidden(
                    "PLATFORM_ADMIN account is not active"
            );
        }

        return reviewer;
    }

    private void validatePendingRequest(
            OwnerOnboardingRequest request
    ) {
        if (request.getStatus()
                != OwnerOnboardingRequestStatus.PENDING) {

            throw OwnerOnboardingException.conflict(
                    "Only pending onboarding requests can be reviewed"
            );
        }
    }

    private void validateApprovalAvailability(
            OwnerOnboardingRequest request
    ) {
        String normalizedEmail =
                request.getOwnerEmail()
                        .trim()
                        .toLowerCase();

        String normalizedShopName =
                request.getShopName()
                        .trim();

        if (appUserRepository.existsByEmail(
                normalizedEmail
        )) {
            throw OwnerOnboardingException.conflict(
                    "An InventoryFlow account already exists for the owner email"
            );
        }

        if (shopRepository.existsByNameIgnoreCase(
                normalizedShopName
        )) {
            throw OwnerOnboardingException.conflict(
                    "A Shop with this name already exists"
            );
        }

        if (ownerInvitationRepository
                .existsByInvitedEmailIgnoreCaseAndStatus(
                        normalizedEmail,
                        OwnerInvitationStatus.PENDING
                )) {
            throw OwnerOnboardingException.conflict(
                    "A pending owner invitation already exists for this email"
            );
        }
    }

    private String normalizeRejectionReason(
            String rejectionReason
    ) {
        if (rejectionReason == null
                || rejectionReason.isBlank()) {

            throw OwnerOnboardingException.badRequest(
                    "Rejection reason is required"
            );
        }

        String normalized =
                rejectionReason.trim();

        if (normalized.length() < 5) {
            throw OwnerOnboardingException.badRequest(
                    "Rejection reason must contain at least 5 characters"
            );
        }

        if (normalized.length() > 500) {
            throw OwnerOnboardingException.badRequest(
                    "Rejection reason must not exceed 500 characters"
            );
        }

        return normalized;
    }

    /**
     * Creates a random value only to satisfy the existing
     * non-null password column.
     *
     * This value is never emailed, returned or logged.
     */
    private String generateUnusablePassword() {

        byte[] randomBytes =
                new byte[48];

        secureRandom.nextBytes(
                randomBytes
        );

        return Base64.getUrlEncoder()
                .withoutPadding()
                .encodeToString(randomBytes);
    }

    private OwnerOnboardingRequestResponse
    toRequestResponse(
            OwnerOnboardingRequest request
    ) {
        AppUser reviewer =
                request.getReviewedByUser();

        return new OwnerOnboardingRequestResponse(
                request.getId(),
                request.getRequestReference(),
                request.getShopName(),
                request.getOwnerName(),
                request.getOwnerEmail(),
                request.getPhone(),
                request.getBusinessType(),
                request.getAddress(),
                request.getMessage(),
                request.getRegistrationSource(),
                request.getStatus(),

                reviewer == null
                        ? null
                        : reviewer.getId(),

                reviewer == null
                        ? null
                        : reviewer.getName(),

                reviewer == null
                        ? null
                        : reviewer.getEmail(),

                request.getReviewedAt(),
                request.getRejectionReason(),
                request.getCreatedAt(),
                request.getUpdatedAt()
        );
    }
}