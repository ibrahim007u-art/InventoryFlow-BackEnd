package com.ibrahim.inventory.common.enums;

/**
 * Lifecycle states for ADMIN and STAFF invitations.
 */
public enum TeamInvitationStatus {

    /**
     * Invitation was sent and can still be accepted,
     * declined, cancelled, or allowed to expire.
     */
    PENDING,

    /**
     * The invited person created an account password.
     *
     * The associated AppUser remains
     * PENDING_ACTIVATION until an authorized
     * OWNER or ADMIN activates the account.
     */
    ACCEPTED,

    /**
     * The invited person rejected the invitation.
     */
    DECLINED,

    /**
     * The invitation passed its expiry date without
     * being accepted.
     */
    EXPIRED,

    /**
     * An authorized OWNER or ADMIN cancelled the
     * invitation before acceptance.
     */
    CANCELLED
}