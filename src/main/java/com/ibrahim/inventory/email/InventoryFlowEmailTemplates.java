package com.ibrahim.inventory.email;

import com.ibrahim.inventory.common.enums.Role;
import org.springframework.stereotype.Component;
import com.ibrahim.inventory.common.enums.ShopStatus;

import java.util.List;

/**
 * Creates business-specific InventoryFlow email models.
 *
 * This class contains email wording and content structure.
 * HTML rendering remains the responsibility of
 * EmailTemplateRenderer.
 */
@Component
public class InventoryFlowEmailTemplates {

    private static final String SECURITY_FOOTER =
            "InventoryFlow Security";

    private static final String ONBOARDING_FOOTER =
            "InventoryFlow Onboarding";

    private static final String PLATFORM_FOOTER =
            "InventoryFlow Platform Administration";

    private static final String TEAM_FOOTER =
            "InventoryFlow Team Management";

    public EmailTemplateModel passwordReset(
            String recipientName,
            String resetLink
    ) {
        return new EmailTemplateModel(
                "Reset your InventoryFlow password securely.",
                "Password security",
                "Reset your InventoryFlow password",
                recipientName,
                List.of(
                        "We received a request to reset the password for your InventoryFlow account.",
                        "Use the secure link below to create a new password."
                ),
                List.of(
                        new EmailDetail(
                                "Link validity",
                                "15 minutes"
                        )
                ),
                new EmailAction(
                        "Reset password",
                        resetLink
                ),
                "This link can be used only for your password reset. If you did not request this change, you can safely ignore this email.",
                SECURITY_FOOTER
        );
    }

    public EmailTemplateModel newOwnerOnboardingRequest(
            String requestReference,
            String shopName,
            String ownerName,
            String ownerEmail,
            String phone,
            String businessType,
            String address,
            String ownerMessage,
            String reviewUrl
    ) {
        return new EmailTemplateModel(
                "A new Shop registration request is waiting for review.",
                "Platform onboarding",
                "New Shop registration request",
                "Platform Administrator",
                List.of(
                        "A Shop owner has submitted a new InventoryFlow registration request.",
                        "Review the submitted business and owner information before approving or rejecting the request."
                ),
                List.of(
                        new EmailDetail(
                                "Request reference",
                                requestReference
                        ),
                        new EmailDetail(
                                "Shop",
                                shopName
                        ),
                        new EmailDetail(
                                "Owner",
                                ownerName
                        ),
                        new EmailDetail(
                                "Owner email",
                                ownerEmail
                        ),
                        new EmailDetail(
                                "Phone",
                                phone
                        ),
                        new EmailDetail(
                                "Business type",
                                businessType
                        ),
                        new EmailDetail(
                                "Address",
                                address
                        ),
                        new EmailDetail(
                                "Owner message",
                                optionalMessage(ownerMessage)
                        )
                ),
                new EmailAction(
                        "Review registration",
                        reviewUrl
                ),
                "Approval creates a pending Shop, pending OWNER account, and secure OWNER invitation. Verify the submitted information carefully.",
                PLATFORM_FOOTER
        );
    }

    public EmailTemplateModel ownerInvitation(
            String ownerName,
            String shopName,
            String invitationLink,
            long expirationHours
    ) {
        return new EmailTemplateModel(
                "Your InventoryFlow Shop registration was approved.",
                "OWNER invitation",
                "Create your OWNER account password",
                ownerName,
                List.of(
                        "Your InventoryFlow registration request has been approved.",
                        "Create a secure password to accept the OWNER invitation for your Shop."
                ),
                List.of(
                        new EmailDetail(
                                "Shop",
                                shopName
                        ),
                        new EmailDetail(
                                "Assigned role",
                                Role.OWNER.name()
                        ),
                        new EmailDetail(
                                "Invitation validity",
                                formatHours(
                                        expirationHours
                                )
                        )
                ),
                new EmailAction(
                        "Create OWNER password",
                        invitationLink
                ),
                "This invitation can be used only once. After creating your password, your OWNER account and Shop will remain pending until final PLATFORM_ADMIN activation.",
                ONBOARDING_FOOTER
        );
    }

    public EmailTemplateModel ownerActivated(
            String ownerName,
            String shopName,
            ShopStatus shopStatus,
            String loginUrl
    ) {
        return new EmailTemplateModel(
                "Your InventoryFlow Shop and OWNER account are now active.",
                "Onboarding complete",
                "Your InventoryFlow Shop is ready",
                ownerName,
                List.of(
                        "Your OWNER account has been activated and your InventoryFlow Shop is now ready to use.",
                        "Sign in to begin managing products, inventory, suppliers, sales, reports, and your Shop team."
                ),
                List.of(
                        new EmailDetail(
                                "Shop",
                                shopName
                        ),
                        new EmailDetail(
                                "Assigned role",
                                Role.OWNER.name()
                        ),
                        new EmailDetail(
                                "Account status",
                                "ACTIVE"
                        ),
                        new EmailDetail(
                                "Shop status",
                                shopStatusName(
                                        shopStatus
                                )
                        )
                ),
                new EmailAction(
                        "Open InventoryFlow",
                        loginUrl
                ),
                "Your Shop currently starts in TRIAL status. Use only your own OWNER credentials and do not share authenticated sessions.",
                ONBOARDING_FOOTER
        );
    }

    public EmailTemplateModel ownerOnboardingRejection(
            String ownerName,
            String shopName,
            String requestReference,
            String rejectionReason
    ) {
        return new EmailTemplateModel(
                "There is an update regarding your InventoryFlow registration request.",
                "Registration update",
                "Your registration request was not approved",
                ownerName,
                List.of(
                        "We reviewed the InventoryFlow registration request submitted for your Shop.",
                        "The request cannot be approved in its current form."
                ),
                List.of(
                        new EmailDetail(
                                "Request reference",
                                requestReference
                        ),
                        new EmailDetail(
                                "Shop",
                                shopName
                        ),
                        new EmailDetail(
                                "Review result",
                                "Rejected"
                        ),
                        new EmailDetail(
                                "Reason",
                                rejectionReason
                        )
                ),
                null,
                "You may submit a new registration request later using corrected or updated business information.",
                ONBOARDING_FOOTER
        );
    }

    public EmailTemplateModel teamInvitation(
            String invitedName,
            Role invitedRole,
            String shopName,
            String invitedByName,
            String personalMessage,
            String invitationLink,
            long expirationHours,
            boolean resent
    ) {
        String heading = resent
                ? "Your team invitation was renewed"
                : "You are invited to join InventoryFlow";

        String previewText = resent
                ? "A new secure team invitation link has been generated."
                : "You have been invited to join an InventoryFlow Shop team.";

        List<String> paragraphs = resent
                ? List.of(
                "A new secure invitation link has been generated for your InventoryFlow account.",
                "Any invitation link sent previously is no longer valid."
        )
                : List.of(
                "You have been invited to join an InventoryFlow Shop team.",
                "Review the invitation details and use the secure link to create your password."
        );

        return new EmailTemplateModel(
                previewText,
                resent
                        ? "Renewed invitation"
                        : "Team invitation",
                heading,
                invitedName,
                paragraphs,
                List.of(
                        new EmailDetail(
                                "Shop",
                                shopName
                        ),
                        new EmailDetail(
                                "Assigned role",
                                roleName(invitedRole)
                        ),
                        new EmailDetail(
                                "Invited by",
                                invitedByName
                        ),
                        new EmailDetail(
                                "Personal message",
                                optionalMessage(
                                        personalMessage
                                )
                        ),
                        new EmailDetail(
                                "Invitation validity",
                                formatHours(
                                        expirationHours
                                )
                        )
                ),
                new EmailAction(
                        "Review invitation",
                        invitationLink
                ),
                "This invitation can be used only once. After creating your password, your account will remain pending until an authorized manager activates it.",
                TEAM_FOOTER
        );
    }

    public EmailTemplateModel invitationAcceptedNotification(
            String managerName,
            String invitedName,
            String invitedEmail,
            Role invitedRole,
            String shopName
    ) {
        return new EmailTemplateModel(
                invitedName
                        + " accepted the InventoryFlow team invitation.",
                "Invitation accepted",
                "A team invitation was accepted",
                managerName,
                List.of(
                        invitedName
                                + " has accepted the team invitation and created an InventoryFlow password.",
                        "The account is still waiting for manual activation and cannot sign in yet."
                ),
                List.of(
                        new EmailDetail(
                                "Team member",
                                invitedName
                        ),
                        new EmailDetail(
                                "Email",
                                invitedEmail
                        ),
                        new EmailDetail(
                                "Role",
                                roleName(invitedRole)
                        ),
                        new EmailDetail(
                                "Shop",
                                shopName
                        ),
                        new EmailDetail(
                                "Account status",
                                "PENDING_ACTIVATION"
                        )
                ),
                null,
                "Review the new account and activate it only after confirming that the team member should receive access.",
                TEAM_FOOTER
        );
    }

    public EmailTemplateModel
    invitationDeclinedNotification(
            String managerName,
            String invitedName,
            String invitedEmail,
            Role invitedRole,
            String shopName
    ) {
        return new EmailTemplateModel(
                invitedName
                        + " declined the InventoryFlow team invitation.",
                "Invitation declined",
                "A team invitation was declined",
                managerName,
                List.of(
                        invitedName
                                + " declined the InventoryFlow team invitation.",
                        "No account was created, and the secure invitation link is no longer valid."
                ),
                List.of(
                        new EmailDetail(
                                "Invited user",
                                invitedName
                        ),
                        new EmailDetail(
                                "Email",
                                invitedEmail
                        ),
                        new EmailDetail(
                                "Assigned role",
                                roleName(
                                        invitedRole
                                )
                        ),
                        new EmailDetail(
                                "Shop",
                                shopName
                        ),
                        new EmailDetail(
                                "Invitation status",
                                "DECLINED"
                        )
                ),
                null,
                "You may create a new invitation later when this person should be invited again. The declined invitation cannot be accepted or reused.",
                TEAM_FOOTER
        );
    }

    public EmailTemplateModel accountActivated(
            String userName,
            Role role,
            String shopName,
            String loginUrl
    ) {
        return new EmailTemplateModel(
                "Your InventoryFlow account is now active.",
                "Account activated",
                "Your InventoryFlow account is active",
                userName,
                List.of(
                        "Your InventoryFlow account has been activated.",
                        "You may now sign in using the password created during invitation acceptance."
                ),
                accountDetails(
                        role,
                        shopName,
                        "ACTIVE"
                ),
                new EmailAction(
                        "Sign in to InventoryFlow",
                        loginUrl
                ),
                "Use only your own account credentials. Do not share your password or authenticated session with another person.",
                TEAM_FOOTER
        );
    }

    public EmailTemplateModel accountDeactivated(
            String userName,
            Role role,
            String shopName
    ) {
        return new EmailTemplateModel(
                "Your InventoryFlow account access has been deactivated.",
                "Account deactivated",
                "Your InventoryFlow account was deactivated",
                userName,
                List.of(
                        "Your InventoryFlow account has been deactivated by an authorized manager.",
                        "You cannot sign in until the account is reactivated."
                ),
                accountDetails(
                        role,
                        shopName,
                        "INACTIVE"
                ),
                null,
                "Existing authenticated sessions have been revoked. Contact your Shop manager when you need clarification about this access change.",
                TEAM_FOOTER
        );
    }

    public EmailTemplateModel accountReactivated(
            String userName,
            Role role,
            String shopName,
            String loginUrl
    ) {
        return new EmailTemplateModel(
                "Your InventoryFlow account access has been restored.",
                "Account reactivated",
                "Your InventoryFlow account was reactivated",
                userName,
                List.of(
                        "Your InventoryFlow account has been reactivated.",
                        "You may now sign in again using your existing password."
                ),
                accountDetails(
                        role,
                        shopName,
                        "ACTIVE"
                ),
                new EmailAction(
                        "Sign in to InventoryFlow",
                        loginUrl
                ),
                "Sessions issued before deactivation remain invalid. Sign in again to start a new authenticated session.",
                TEAM_FOOTER
        );
    }

    private List<EmailDetail> accountDetails(
            Role role,
            String shopName,
            String accountStatus
    ) {
        return List.of(
                new EmailDetail(
                        "Shop",
                        shopName
                ),
                new EmailDetail(
                        "Role",
                        roleName(role)
                ),
                new EmailDetail(
                        "Account status",
                        accountStatus
                )
        );
    }

    private String roleName(
            Role role
    ) {
        return role == null
                ? "Not available"
                : role.name();
    }

    private String shopStatusName(
            ShopStatus shopStatus
    ) {
        return shopStatus == null
                ? "Not available"
                : shopStatus.name();
    }

    private String optionalMessage(
            String message
    ) {
        if (message == null
                || message.isBlank()) {

            return "No additional message was provided.";
        }

        return message.trim();
    }

    private String formatHours(
            long expirationHours
    ) {
        if (expirationHours <= 0) {
            throw new IllegalArgumentException(
                    "Invitation expiration hours must be greater than zero"
            );
        }

        return expirationHours
                + (
                expirationHours == 1
                        ? " hour"
                        : " hours"
        );
    }
}