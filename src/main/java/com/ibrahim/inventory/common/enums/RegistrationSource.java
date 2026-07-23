package com.ibrahim.inventory.common.enums;

public enum RegistrationSource {

    /**
     * The owner discovered InventoryFlow through
     * the normal public website.
     */
    WEBSITE,

    /**
     * The founder personally shared the public
     * registration link with the Shop Owner.
     */
    FOUNDER_SHARED_LINK,

    /**
     * The registration link was shared through WhatsApp.
     */
    WHATSAPP,

    /**
     * Another customer or business referred the owner.
     */
    REFERRAL,

    /**
     * The owner arrived through social media.
     */
    SOCIAL_MEDIA,

    /**
     * Any source not represented by the existing values.
     */
    OTHER
}