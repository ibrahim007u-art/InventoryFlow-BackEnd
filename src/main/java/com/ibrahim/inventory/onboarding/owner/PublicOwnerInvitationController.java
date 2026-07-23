package com.ibrahim.inventory.onboarding.owner;

import com.ibrahim.inventory.onboarding.owner.dto.AcceptOwnerInvitationRequest;
import com.ibrahim.inventory.onboarding.owner.dto.OwnerInvitationAcceptedResponse;
import com.ibrahim.inventory.onboarding.owner.dto.OwnerInvitationValidationResponse;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/public/owner-invitations")
public class PublicOwnerInvitationController {

    private final OwnerInvitationAcceptanceService
            ownerInvitationAcceptanceService;

    public PublicOwnerInvitationController(
            OwnerInvitationAcceptanceService
                    ownerInvitationAcceptanceService
    ) {
        this.ownerInvitationAcceptanceService =
                ownerInvitationAcceptanceService;
    }

    /**
     * Used when the invitation page first opens.
     */
    @GetMapping("/validate")
    public ResponseEntity<OwnerInvitationValidationResponse>
    validateInvitation(
            @RequestParam String token
    ) {
        return ResponseEntity.ok(
                ownerInvitationAcceptanceService
                        .validateInvitation(token)
        );
    }

    /**
     * Used when the owner submits the password form.
     */
    @PostMapping("/accept")
    public ResponseEntity<OwnerInvitationAcceptedResponse>
    acceptInvitation(
            @Valid
            @RequestBody
            AcceptOwnerInvitationRequest request
    ) {
        return ResponseEntity.ok(
                ownerInvitationAcceptanceService
                        .acceptInvitation(request)
        );
    }
}