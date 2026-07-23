package com.ibrahim.inventory.email;

import com.ibrahim.inventory.common.enums.Role;
import com.ibrahim.inventory.exception.EmailSendException;
import com.ibrahim.inventory.team.TeamInvitationEmailService;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;
import com.ibrahim.inventory.common.enums.ShopStatus;

/**
 * Central InventoryFlow email delivery service.
 *
 * Responsibilities:
 * - construct secure frontend links;
 * - select the correct business email model;
 * - render the shared professional HTML layout;
 * - deliver the resulting MIME email.
 *
 * Business-specific wording belongs to
 * InventoryFlowEmailTemplates.
 *
 * HTML layout and escaping belong to
 * EmailTemplateRenderer.
 */
@Service
public class EmailService
        implements TeamInvitationEmailService {

    private final JavaMailSender javaMailSender;

    private final EmailLinkBuilder emailLinkBuilder;

    private final InventoryFlowEmailTemplates
            emailTemplates;

    private final EmailTemplateRenderer
            emailTemplateRenderer;

    private final String fromEmail;

    private final String platformNotificationEmail;

    public EmailService(
            JavaMailSender javaMailSender,
            EmailLinkBuilder emailLinkBuilder,
            InventoryFlowEmailTemplates emailTemplates,
            EmailTemplateRenderer emailTemplateRenderer,

            @Value("${spring.mail.username}")
            String fromEmail,

            @Value("${app.platform.notification-email}")
            String platformNotificationEmail
    ) {
        this.javaMailSender =
                javaMailSender;

        this.emailLinkBuilder =
                emailLinkBuilder;

        this.emailTemplates =
                emailTemplates;

        this.emailTemplateRenderer =
                emailTemplateRenderer;

        this.fromEmail =
                requireEmailConfiguration(
                        fromEmail,
                        "Mail sender address"
                );

        this.platformNotificationEmail =
                requireEmailConfiguration(
                        platformNotificationEmail,
                        "Platform notification email"
                );
    }

    /**
     * Sends a secure password-reset link.
     */
    public void sendPasswordResetEmail(
            String toEmail,
            String name,
            String resetToken
    ) {
        String resetLink =
                emailLinkBuilder
                        .buildPasswordResetLink(
                                resetToken
                        );

        EmailTemplateModel model =
                emailTemplates.passwordReset(
                        name,
                        resetLink
                );

        sendRenderedEmail(
                toEmail,
                "Reset your InventoryFlow password",
                model,
                "Failed to send password reset email"
        );
    }

    /**
     * Notifies the PLATFORM_ADMIN that a new public
     * Shop registration request requires review.
     */
    public void sendNewOwnerOnboardingRequestEmail(
            String requestReference,
            String shopName,
            String ownerName,
            String ownerEmail,
            String phone,
            String businessType,
            String address,
            String message
    ) {
        String reviewUrl =
                emailLinkBuilder
                        .getPlatformOnboardingLink();

        EmailTemplateModel model =
                emailTemplates
                        .newOwnerOnboardingRequest(
                                requestReference,
                                shopName,
                                ownerName,
                                ownerEmail,
                                phone,
                                businessType,
                                address,
                                message,
                                reviewUrl
                        );

        sendRenderedEmail(
                platformNotificationEmail,
                "New InventoryFlow Shop registration request",
                model,
                "Failed to send founder onboarding notification email"
        );
    }

    /**
     * Sends the secure OWNER account setup invitation
     * after PLATFORM_ADMIN approval.
     */
    public void sendOwnerInvitationEmail(
            String toEmail,
            String ownerName,
            String shopName,
            String rawInvitationToken,
            long expirationHours
    ) {
        String invitationLink =
                emailLinkBuilder
                        .buildOwnerInvitationLink(
                                rawInvitationToken
                        );

        EmailTemplateModel model =
                emailTemplates.ownerInvitation(
                        ownerName,
                        shopName,
                        invitationLink,
                        expirationHours
                );

        sendRenderedEmail(
                toEmail,
                "Set up your InventoryFlow OWNER account",
                model,
                "Failed to send owner invitation email"
        );
    }

    /**
     * Notifies an OWNER after final PLATFORM_ADMIN
     * activation completes.
     */
    public void sendOwnerActivatedEmail(
            String ownerEmail,
            String ownerName,
            String shopName,
            ShopStatus shopStatus
    ) {
        String loginUrl =
                emailLinkBuilder.getLoginLink();

        EmailTemplateModel model =
                emailTemplates.ownerActivated(
                        ownerName,
                        shopName,
                        shopStatus,
                        loginUrl
                );

        sendRenderedEmail(
                ownerEmail,
                "Your InventoryFlow Shop is ready",
                model,
                "Failed to send OWNER activation email"
        );
    }

    /**
     * Informs a Shop owner that the registration request
     * was rejected.
     */
    public void sendOwnerOnboardingRejectionEmail(
            String toEmail,
            String ownerName,
            String shopName,
            String requestReference,
            String rejectionReason
    ) {
        EmailTemplateModel model =
                emailTemplates
                        .ownerOnboardingRejection(
                                ownerName,
                                shopName,
                                requestReference,
                                rejectionReason
                        );

        sendRenderedEmail(
                toEmail,
                "InventoryFlow registration request update",
                model,
                "Failed to send onboarding rejection email"
        );
    }

    /**
     * Sends the first ADMIN or STAFF invitation.
     */
    @Override
    public void sendTeamInvitation(
            String invitedEmail,
            String invitedName,
            Role invitedRole,
            String shopName,
            String invitedByName,
            String personalMessage,
            String rawToken,
            long expirationHours
    ) {
        String invitationLink =
                emailLinkBuilder
                        .buildTeamInvitationLink(
                                rawToken
                        );

        EmailTemplateModel model =
                emailTemplates.teamInvitation(
                        invitedName,
                        invitedRole,
                        shopName,
                        invitedByName,
                        personalMessage,
                        invitationLink,
                        expirationHours,
                        false
                );

        String subject =
                "You are invited to join "
                        + normalizeSubjectValue(
                        shopName,
                        "InventoryFlow"
                )
                        + " on InventoryFlow";

        sendRenderedEmail(
                invitedEmail,
                subject,
                model,
                "Failed to send team invitation email"
        );
    }

    /**
     * Sends a renewed ADMIN or STAFF invitation after
     * secure token rotation.
     */
    @Override
    public void resendTeamInvitation(
            String invitedEmail,
            String invitedName,
            Role invitedRole,
            String shopName,
            String invitedByName,
            String personalMessage,
            String rawToken,
            long expirationHours
    ) {
        String invitationLink =
                emailLinkBuilder
                        .buildTeamInvitationLink(
                                rawToken
                        );

        EmailTemplateModel model =
                emailTemplates.teamInvitation(
                        invitedName,
                        invitedRole,
                        shopName,
                        invitedByName,
                        personalMessage,
                        invitationLink,
                        expirationHours,
                        true
                );

        sendRenderedEmail(
                invitedEmail,
                "Your InventoryFlow invitation was renewed",
                model,
                "Failed to resend team invitation email"
        );
    }

    /**
     * Notifies the original OWNER or ADMIN after an
     * invited user creates an account password.
     */
    @Override
    public void sendInvitationAcceptedNotification(
            String managerEmail,
            String managerName,
            String invitedName,
            String invitedEmail,
            Role invitedRole,
            String shopName
    ) {
        EmailTemplateModel model =
                emailTemplates
                        .invitationAcceptedNotification(
                                managerName,
                                invitedName,
                                invitedEmail,
                                invitedRole,
                                shopName
                        );

        String subject =
                normalizeSubjectValue(
                        invitedName,
                        "A team member"
                )
                        + " accepted the InventoryFlow invitation";

        sendRenderedEmail(
                managerEmail,
                subject,
                model,
                "Failed to send invitation acceptance notification"
        );
    }

    /**
     * Notifies the original OWNER or ADMIN after an
     * invited user declines a team invitation.
     */
    @Override
    public void sendInvitationDeclinedNotification(
            String managerEmail,
            String managerName,
            String invitedName,
            String invitedEmail,
            Role invitedRole,
            String shopName
    ) {
        EmailTemplateModel model =
                emailTemplates
                        .invitationDeclinedNotification(
                                managerName,
                                invitedName,
                                invitedEmail,
                                invitedRole,
                                shopName
                        );

        String subject =
                normalizeSubjectValue(
                        invitedName,
                        "A team member"
                )
                        + " declined the InventoryFlow invitation";

        sendRenderedEmail(
                managerEmail,
                subject,
                model,
                "Failed to send invitation decline notification"
        );
    }

    /**
     * Notifies a user that the account is now ACTIVE.
     */
    @Override
    public void sendAccountActivatedEmail(
            String userEmail,
            String userName,
            Role role,
            String shopName
    ) {
        String loginUrl =
                emailLinkBuilder.getLoginLink();

        EmailTemplateModel model =
                emailTemplates.accountActivated(
                        userName,
                        role,
                        shopName,
                        loginUrl
                );

        sendRenderedEmail(
                userEmail,
                "Your InventoryFlow account is active",
                model,
                "Failed to send account activation email"
        );
    }

    /**
     * Notifies a user that the account has been set to
     * INACTIVE and existing sessions have been revoked.
     */
    @Override
    public void sendAccountDeactivatedEmail(
            String userEmail,
            String userName,
            Role role,
            String shopName
    ) {
        EmailTemplateModel model =
                emailTemplates.accountDeactivated(
                        userName,
                        role,
                        shopName
                );

        sendRenderedEmail(
                userEmail,
                "Your InventoryFlow account was deactivated",
                model,
                "Failed to send account deactivation email"
        );
    }

    /**
     * Notifies a user that the account has returned to
     * ACTIVE status.
     */
    @Override
    public void sendAccountReactivatedEmail(
            String userEmail,
            String userName,
            Role role,
            String shopName
    ) {
        String loginUrl =
                emailLinkBuilder.getLoginLink();

        EmailTemplateModel model =
                emailTemplates.accountReactivated(
                        userName,
                        role,
                        shopName,
                        loginUrl
                );

        sendRenderedEmail(
                userEmail,
                "Your InventoryFlow account was reactivated",
                model,
                "Failed to send account reactivation email"
        );
    }

    /**
     * Renders an email model and passes the resulting
     * HTML to the central MIME delivery method.
     */
    private void sendRenderedEmail(
            String toEmail,
            String subject,
            EmailTemplateModel model,
            String failureMessage
    ) {
        String htmlContent =
                emailTemplateRenderer.render(
                        model
                );

        sendHtmlEmail(
                requireRecipientEmail(toEmail),
                requireSubject(subject),
                htmlContent,
                failureMessage
        );
    }

    /**
     * Central SMTP and MIME delivery boundary.
     */
    private void sendHtmlEmail(
            String toEmail,
            String subject,
            String htmlContent,
            String failureMessage
    ) {
        try {
            MimeMessage message =
                    javaMailSender
                            .createMimeMessage();

            MimeMessageHelper helper =
                    new MimeMessageHelper(
                            message,
                            true,
                            "UTF-8"
                    );

            helper.setFrom(fromEmail);
            helper.setTo(toEmail);
            helper.setSubject(subject);
            helper.setText(
                    requireHtmlContent(
                            htmlContent
                    ),
                    true
            );

            javaMailSender.send(
                    message
            );

        } catch (
                MessagingException
                | MailException exception
        ) {
            throw new EmailSendException(
                    failureMessage
            );
        }
    }

    private String requireEmailConfiguration(
            String value,
            String propertyName
    ) {
        if (value == null
                || value.isBlank()) {

            throw new IllegalArgumentException(
                    propertyName + " is required"
            );
        }

        return value.trim();
    }

    private String requireRecipientEmail(
            String toEmail
    ) {
        if (toEmail == null
                || toEmail.isBlank()) {

            throw new IllegalArgumentException(
                    "Email recipient is required"
            );
        }

        return toEmail.trim();
    }

    private String requireSubject(
            String subject
    ) {
        if (subject == null
                || subject.isBlank()) {

            throw new IllegalArgumentException(
                    "Email subject is required"
            );
        }

        return subject.trim();
    }

    private String requireHtmlContent(
            String htmlContent
    ) {
        if (htmlContent == null
                || htmlContent.isBlank()) {

            throw new IllegalArgumentException(
                    "Email HTML content is required"
            );
        }

        return htmlContent;
    }

    private String normalizeSubjectValue(
            String value,
            String fallback
    ) {
        if (value == null
                || value.isBlank()) {

            return fallback;
        }

        String normalized =
                value.trim()
                        .replace('\r', ' ')
                        .replace('\n', ' ');

        return normalized.length() <= 100
                ? normalized
                : normalized.substring(
                0,
                100
        );
    }
}