package com.ibrahim.inventory.common.enums;

public enum OwnerOnboardingRequestStatus {

    /**
     * The Shop Owner submitted the registration request,
     * but the founder has not reviewed it yet.
     */
    PENDING,

    /**
     * The founder approved the request.
     *
     * Approval later creates:
     * - Shop
     * - OWNER account
     * - Owner invitation
     */
    APPROVED,

    /**
     * The founder rejected the registration request.
     */
    REJECTED
}