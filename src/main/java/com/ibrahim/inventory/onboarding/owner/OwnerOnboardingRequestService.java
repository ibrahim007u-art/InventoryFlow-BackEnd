package com.ibrahim.inventory.onboarding.owner;

import com.ibrahim.inventory.common.enums.OwnerOnboardingRequestStatus;
import com.ibrahim.inventory.common.enums.RegistrationSource;
import com.ibrahim.inventory.email.EmailService;
import com.ibrahim.inventory.exception.OwnerOnboardingException;
import com.ibrahim.inventory.onboarding.owner.dto.CreateOwnerOnboardingRequest;
import com.ibrahim.inventory.onboarding.owner.dto.OwnerOnboardingRequestSubmittedResponse;
import com.ibrahim.inventory.repository.ShopRepository;
import com.ibrahim.inventory.user.AppUserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.HexFormat;
import java.util.List;

import com.ibrahim.inventory.exception.EmailSendException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Service
public class OwnerOnboardingRequestService {

    private static final Logger LOGGER =
            LoggerFactory.getLogger(
                    OwnerOnboardingRequestService.class
            );

    private static final String REQUEST_REFERENCE_PREFIX =
            "IF-REQ-";

    private static final int MAX_REFERENCE_ATTEMPTS =
            10;

    private static final List<OwnerOnboardingRequestStatus>
            BLOCKING_REQUEST_STATUSES =
            List.of(
                    OwnerOnboardingRequestStatus.PENDING,
                    OwnerOnboardingRequestStatus.APPROVED
            );

    private final OwnerOnboardingRequestRepository
            ownerOnboardingRequestRepository;

    private final AppUserRepository appUserRepository;
    private final ShopRepository shopRepository;
    private final EmailService emailService;

    private final SecureRandom secureRandom =
            new SecureRandom();

    public OwnerOnboardingRequestService(
            OwnerOnboardingRequestRepository
                    ownerOnboardingRequestRepository,
            AppUserRepository appUserRepository,
            ShopRepository shopRepository,
            EmailService emailService
    ) {
        this.ownerOnboardingRequestRepository =
                ownerOnboardingRequestRepository;

        this.appUserRepository =
                appUserRepository;

        this.shopRepository =
                shopRepository;

        this.emailService =
                emailService;
    }

    /**
     * Stores a public Shop registration request
     * and emails the founder.
     *
     * No Shop, OWNER account, password or invitation
     * is created at this stage.
     */
    @Transactional
    public OwnerOnboardingRequestSubmittedResponse
    submitRequest(
            CreateOwnerOnboardingRequest request
    ) {
        String normalizedShopName =
                normalizeRequiredText(
                        request.getShopName()
                );

        String normalizedOwnerName =
                normalizeRequiredText(
                        request.getOwnerName()
                );

        String normalizedEmail =
                normalizeEmail(
                        request.getOwnerEmail()
                );

        String normalizedPhone =
                normalizeRequiredText(
                        request.getPhone()
                );

        String normalizedBusinessType =
                normalizeRequiredText(
                        request.getBusinessType()
                );

        String normalizedAddress =
                normalizeRequiredText(
                        request.getAddress()
                );

        String normalizedMessage =
                normalizeOptionalText(
                        request.getMessage()
                );

        RegistrationSource registrationSource =
                request.getRegistrationSource() == null
                        ? RegistrationSource.WEBSITE
                        : request.getRegistrationSource();

        validateEmailAvailability(
                normalizedEmail
        );

        validateRequestAvailability(
                normalizedEmail,
                normalizedShopName
        );

        String requestReference =
                generateUniqueRequestReference();

        LocalDateTime submittedAt =
                LocalDateTime.now();

        OwnerOnboardingRequest onboardingRequest =
                new OwnerOnboardingRequest();

        onboardingRequest.setRequestReference(
                requestReference
        );

        onboardingRequest.setShopName(
                normalizedShopName
        );

        onboardingRequest.setOwnerName(
                normalizedOwnerName
        );

        onboardingRequest.setOwnerEmail(
                normalizedEmail
        );

        onboardingRequest.setPhone(
                normalizedPhone
        );

        onboardingRequest.setBusinessType(
                normalizedBusinessType
        );

        onboardingRequest.setAddress(
                normalizedAddress
        );

        onboardingRequest.setMessage(
                normalizedMessage
        );

        onboardingRequest.setRegistrationSource(
                registrationSource
        );

        onboardingRequest.setStatus(
                OwnerOnboardingRequestStatus.PENDING
        );

        onboardingRequest.setReviewedByUser(null);
        onboardingRequest.setReviewedAt(null);
        onboardingRequest.setRejectionReason(null);

        ownerOnboardingRequestRepository.save(
                onboardingRequest
        );

        sendFounderNotificationSafely(
                onboardingRequest
        );

        return new OwnerOnboardingRequestSubmittedResponse(
                requestReference,
                OwnerOnboardingRequestStatus.PENDING,
                "Your InventoryFlow registration request has been submitted successfully.",
                submittedAt
        );
    }

    /**
     * The public registration request has already been
     * persisted before this informational notification is
     * attempted.
     *
     * SMTP or template failure must not remove a valid
     * onboarding request.
     */
    private void sendFounderNotificationSafely(
            OwnerOnboardingRequest onboardingRequest
    ) {
        try {
            emailService
                    .sendNewOwnerOnboardingRequestEmail(
                            onboardingRequest
                                    .getRequestReference(),

                            onboardingRequest
                                    .getShopName(),

                            onboardingRequest
                                    .getOwnerName(),

                            onboardingRequest
                                    .getOwnerEmail(),

                            onboardingRequest
                                    .getPhone(),

                            onboardingRequest
                                    .getBusinessType(),

                            onboardingRequest
                                    .getAddress(),

                            onboardingRequest
                                    .getMessage()
                    );

        } catch (
                EmailSendException
                | IllegalArgumentException exception
        ) {
            LOGGER.warn(
                    "Owner onboarding request {} was stored, but the founder notification email could not be delivered",
                    onboardingRequest
                            .getRequestReference(),
                    exception
            );
        }
    }

    private void validateEmailAvailability(
            String normalizedEmail
    ) {
        if (appUserRepository.existsByEmail(
                normalizedEmail
        )) {
            throw OwnerOnboardingException.conflict(
                    "An InventoryFlow account already exists for this email"
            );
        }
    }

    private void validateRequestAvailability(
            String normalizedEmail,
            String normalizedShopName
    ) {
        boolean emailRequestExists =
                ownerOnboardingRequestRepository
                        .existsByOwnerEmailIgnoreCaseAndStatusIn(
                                normalizedEmail,
                                BLOCKING_REQUEST_STATUSES
                        );

        if (emailRequestExists) {
            throw OwnerOnboardingException.conflict(
                    "An active onboarding request already exists for this email"
            );
        }

        boolean shopRequestExists =
                ownerOnboardingRequestRepository
                        .existsByShopNameIgnoreCaseAndStatusIn(
                                normalizedShopName,
                                BLOCKING_REQUEST_STATUSES
                        );

        if (shopRequestExists) {
            throw OwnerOnboardingException.conflict(
                    "An active onboarding request already exists for this Shop"
            );
        }

        if (shopRepository.existsByNameIgnoreCase(
                normalizedShopName
        )) {
            throw OwnerOnboardingException.conflict(
                    "A Shop with this name already exists"
            );
        }
    }

    private String generateUniqueRequestReference() {

        for (
                int attempt = 0;
                attempt < MAX_REFERENCE_ATTEMPTS;
                attempt++
        ) {
            byte[] randomBytes =
                    new byte[4];

            secureRandom.nextBytes(
                    randomBytes
            );

            String randomPart =
                    HexFormat.of()
                            .withUpperCase()
                            .formatHex(randomBytes);

            String reference =
                    REQUEST_REFERENCE_PREFIX
                            + randomPart;

            if (!ownerOnboardingRequestRepository
                    .existsByRequestReference(reference)) {

                return reference;
            }
        }

        throw new IllegalStateException(
                "Could not generate a unique onboarding request reference"
        );
    }

    private String normalizeEmail(
            String email
    ) {
        return normalizeRequiredText(email)
                .toLowerCase();
    }

    private String normalizeRequiredText(
            String value
    ) {
        return value.trim();
    }

    private String normalizeOptionalText(
            String value
    ) {
        if (value == null || value.isBlank()) {
            return null;
        }

        return value.trim();
    }
}