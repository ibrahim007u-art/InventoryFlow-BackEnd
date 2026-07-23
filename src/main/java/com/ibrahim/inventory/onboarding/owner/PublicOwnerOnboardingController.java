package com.ibrahim.inventory.onboarding.owner;

import com.ibrahim.inventory.onboarding.owner.dto.CreateOwnerOnboardingRequest;
import com.ibrahim.inventory.onboarding.owner.dto.OwnerOnboardingRequestSubmittedResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(
        "/api/public/owner-onboarding"
)
public class PublicOwnerOnboardingController {

    private final OwnerOnboardingRequestService
            ownerOnboardingRequestService;

    public PublicOwnerOnboardingController(
            OwnerOnboardingRequestService
                    ownerOnboardingRequestService
    ) {
        this.ownerOnboardingRequestService =
                ownerOnboardingRequestService;
    }

    /**
     * Public Shop registration endpoint.
     *
     * This stores only a founder-review request.
     */
    @PostMapping("/requests")
    public ResponseEntity
            <OwnerOnboardingRequestSubmittedResponse>
    submitRegistrationRequest(
            @Valid
            @RequestBody
            CreateOwnerOnboardingRequest request
    ) {
        OwnerOnboardingRequestSubmittedResponse response =
                ownerOnboardingRequestService
                        .submitRequest(request);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }
}