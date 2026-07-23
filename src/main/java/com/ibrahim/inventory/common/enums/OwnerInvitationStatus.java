package com.ibrahim.inventory.common.enums;

public enum OwnerInvitationStatus {

    /**
     * Invitation has been created and emailed,
     * but the Shop Owner has not responded.
     */
    PENDING,

    /**
     * The Shop Owner accepted the invitation
     * and completed password setup.
     */
    ACCEPTED,

    /**
     * The Shop Owner rejected the invitation.
     */
    DECLINED,

    /**
     * The invitation validity period ended.
     */
    EXPIRED,

    /**
     * The PLATFORM_ADMIN cancelled the invitation.
     */
    CANCELLED
}