package com.ibrahim.inventory.email;

import com.ibrahim.inventory.common.enums.Role;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import com.ibrahim.inventory.common.enums.ShopStatus;

class InventoryFlowEmailTemplatesTest {

    private final InventoryFlowEmailTemplates templates =
            new InventoryFlowEmailTemplates();

    @Test
    void passwordResetShouldCreateSecureActionModel() {
        EmailTemplateModel model =
                templates.passwordReset(
                        "Muhammed Ibrahim",
                        "https://example.com/reset-password?token=abc"
                );

        assertEquals(
                "Reset your InventoryFlow password",
                model.heading()
        );

        assertEquals(
                "Muhammed Ibrahim",
                model.recipientName()
        );

        assertEquals(
                "Reset password",
                model.primaryAction().label()
        );

        assertEquals(
                "https://example.com/reset-password?token=abc",
                model.primaryAction().url()
        );

        assertTrue(
                model.notice()
                        .contains(
                                "did not request"
                        )
        );
    }

    @Test
    void ownerInvitationShouldContainPendingActivationMessage() {
        EmailTemplateModel model =
                templates.ownerInvitation(
                        "Ibrahim",
                        "Ibrahim Stores",
                        "https://example.com/owner-invitation?token=abc",
                        24
                );

        assertEquals(
                "Create your OWNER account password",
                model.heading()
        );

        assertTrue(
                model.details()
                        .stream()
                        .anyMatch(detail ->
                                detail.label()
                                        .equals(
                                                "Assigned role"
                                        )
                                        &&
                                        detail.value()
                                                .equals(
                                                        "OWNER"
                                                )
                        )
        );

        assertTrue(
                model.notice()
                        .contains(
                                "final PLATFORM_ADMIN activation"
                        )
        );
    }

    @Test
    void teamInvitationShouldSupportRenewedInvitation() {
        EmailTemplateModel model =
                templates.teamInvitation(
                        "Aisha",
                        Role.ADMIN,
                        "Ibrahim Stores",
                        "Muhammed Ibrahim",
                        null,
                        "https://example.com/team-invitation?token=abc",
                        72,
                        true
                );

        assertEquals(
                "Your team invitation was renewed",
                model.heading()
        );

        assertTrue(
                model.paragraphs()
                        .stream()
                        .anyMatch(paragraph ->
                                paragraph.contains(
                                        "previously is no longer valid"
                                )
                        )
        );

        assertTrue(
                model.details()
                        .stream()
                        .anyMatch(detail ->
                                detail.label()
                                        .equals(
                                                "Personal message"
                                        )
                                        &&
                                        detail.value()
                                                .equals(
                                                        "No additional message was provided."
                                                )
                        )
        );
    }

    @Test
    void accountDeactivatedShouldNotContainLoginAction() {
        EmailTemplateModel model =
                templates.accountDeactivated(
                        "Aisha",
                        Role.STAFF,
                        "Ibrahim Stores"
                );

        assertNull(
                model.primaryAction()
        );

        assertTrue(
                model.notice()
                        .contains(
                                "sessions have been revoked"
                        )
        );
    }

    @Test
    void accountReactivatedShouldContainLoginAction() {
        EmailTemplateModel model =
                templates.accountReactivated(
                        "Aisha",
                        Role.STAFF,
                        "Ibrahim Stores",
                        "https://example.com/login"
                );

        assertEquals(
                "Sign in to InventoryFlow",
                model.primaryAction().label()
        );

        assertEquals(
                "https://example.com/login",
                model.primaryAction().url()
        );
    }

    @Test
    void invitationExpirationShouldRejectInvalidValue() {
        IllegalArgumentException exception =
                assertThrows(
                        IllegalArgumentException.class,
                        () ->
                                templates.ownerInvitation(
                                        "Ibrahim",
                                        "Ibrahim Stores",
                                        "https://example.com/invitation",
                                        0
                                )
                );

        assertEquals(
                "Invitation expiration hours must be greater than zero",
                exception.getMessage()
        );
    }

    @Test
    void ownerActivatedShouldContainTrialAndLoginDetails() {
        EmailTemplateModel model =
                templates.ownerActivated(
                        "Muhammed Ibrahim",
                        "Ibrahim Stores",
                        ShopStatus.TRIAL,
                        "https://example.com/login"
                );

        assertEquals(
                "Your InventoryFlow Shop is ready",
                model.heading()
        );

        assertEquals(
                "Open InventoryFlow",
                model.primaryAction().label()
        );

        assertEquals(
                "https://example.com/login",
                model.primaryAction().url()
        );

        assertTrue(
                model.details()
                        .stream()
                        .anyMatch(detail ->
                                detail.label()
                                        .equals(
                                                "Assigned role"
                                        )
                                        &&
                                        detail.value()
                                                .equals(
                                                        "OWNER"
                                                )
                        )
        );

        assertTrue(
                model.details()
                        .stream()
                        .anyMatch(detail ->
                                detail.label()
                                        .equals(
                                                "Shop status"
                                        )
                                        &&
                                        detail.value()
                                                .equals(
                                                        "TRIAL"
                                                )
                        )
        );

        assertTrue(
                model.details()
                        .stream()
                        .anyMatch(detail ->
                                detail.label()
                                        .equals(
                                                "Account status"
                                        )
                                        &&
                                        detail.value()
                                                .equals(
                                                        "ACTIVE"
                                                )
                        )
        );
    }
    @Test
    void invitationDeclinedNotificationShouldContainDeclineDetails() {
        EmailTemplateModel model =
                templates
                        .invitationDeclinedNotification(
                                "Muhammed Ibrahim",
                                "Aisha Rahman",
                                "aisha@example.com",
                                Role.ADMIN,
                                "Ibrahim Stores"
                        );

        assertEquals(
                "A team invitation was declined",
                model.heading()
        );

        assertEquals(
                "Muhammed Ibrahim",
                model.recipientName()
        );

        assertNull(
                model.primaryAction()
        );

        assertTrue(
                model.details()
                        .stream()
                        .anyMatch(detail ->
                                detail.label()
                                        .equals(
                                                "Assigned role"
                                        )
                                        &&
                                        detail.value()
                                                .equals(
                                                        "ADMIN"
                                                )
                        )
        );

        assertTrue(
                model.details()
                        .stream()
                        .anyMatch(detail ->
                                detail.label()
                                        .equals(
                                                "Invitation status"
                                        )
                                        &&
                                        detail.value()
                                                .equals(
                                                        "DECLINED"
                                                )
                        )
        );

        assertTrue(
                model.notice()
                        .contains(
                                "cannot be accepted or reused"
                        )
        );
    }

}