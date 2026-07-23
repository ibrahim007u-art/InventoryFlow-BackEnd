package com.ibrahim.inventory.onboarding.owner;

import com.ibrahim.inventory.common.enums.OwnerOnboardingRequestStatus;
import com.ibrahim.inventory.exception.OwnerOnboardingException;
import com.ibrahim.inventory.onboarding.owner.dto.OwnerOnboardingApprovalResponse;
import com.ibrahim.inventory.onboarding.owner.dto.OwnerOnboardingRequestResponse;
import com.ibrahim.inventory.onboarding.owner.dto.RejectOwnerOnboardingRequest;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/platform/owner-onboarding")
public class PlatformOwnerOnboardingController {

    private final PlatformOwnerOnboardingService
            platformOwnerOnboardingService;

    public PlatformOwnerOnboardingController(
            PlatformOwnerOnboardingService
                    platformOwnerOnboardingService
    ) {
        this.platformOwnerOnboardingService =
                platformOwnerOnboardingService;
    }

    /**
     * Lists all onboarding requests.
     *
     * Optional filter:
     * ?status=PENDING
     * ?status=APPROVED
     * ?status=REJECTED
     */
    @GetMapping("/requests")
    public ResponseEntity<List<OwnerOnboardingRequestResponse>>
    getRequests(
            @RequestParam(required = false)
            OwnerOnboardingRequestStatus status
    ) {
        return ResponseEntity.ok(
                platformOwnerOnboardingService
                        .getRequests(status)
        );
    }

    /**
     * Returns one onboarding request.
     */
    @GetMapping("/requests/{requestId}")
    public ResponseEntity<OwnerOnboardingRequestResponse>
    getRequestById(
            @PathVariable Long requestId
    ) {
        return ResponseEntity.ok(
                platformOwnerOnboardingService
                        .getRequestById(requestId)
        );
    }

    /**
     * Approves a pending registration request.
     *
     * Creates:
     * - Shop
     * - OWNER account
     * - owner invitation
     */
    @PostMapping("/requests/{requestId}/approve")
    public ResponseEntity<OwnerOnboardingApprovalResponse>
    approveRequest(
            @PathVariable Long requestId,
            Authentication authentication
    ) {
        String reviewerEmail =
                getAuthenticatedEmail(authentication);

        return ResponseEntity.ok(
                platformOwnerOnboardingService
                        .approveRequest(
                                requestId,
                                reviewerEmail
                        )
        );
    }

    /**
     * Rejects a pending registration request.
     */
    @PostMapping("/requests/{requestId}/reject")
    public ResponseEntity<OwnerOnboardingRequestResponse>
    rejectRequest(
            @PathVariable Long requestId,

            @Valid
            @RequestBody
            RejectOwnerOnboardingRequest request,

            Authentication authentication
    ) {
        String reviewerEmail =
                getAuthenticatedEmail(authentication);

        return ResponseEntity.ok(
                platformOwnerOnboardingService
                        .rejectRequest(
                                requestId,
                                request.getRejectionReason(),
                                reviewerEmail
                        )
        );
    }

    private String getAuthenticatedEmail(
            Authentication authentication
    ) {
        if (authentication == null
                || !authentication.isAuthenticated()
                || authentication.getName() == null
                || authentication.getName().isBlank()) {

            throw OwnerOnboardingException.forbidden(
                    "Authenticated PLATFORM_ADMIN is required"
            );
        }

        return authentication.getName();
    }
}