package com.ibrahim.inventory.auth.passwordreset;

import com.ibrahim.inventory.auth.dto.ForgotPasswordRequest;
import com.ibrahim.inventory.auth.dto.ForgotPasswordResponse;
import com.ibrahim.inventory.auth.dto.ResetPasswordRequest;
import com.ibrahim.inventory.auth.dto.ResetPasswordResponse;
import com.ibrahim.inventory.exception.PasswordResetException;
import com.ibrahim.inventory.user.AppUser;
import com.ibrahim.inventory.user.AppUserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Optional;
import com.ibrahim.inventory.email.EmailService;

import com.ibrahim.inventory.security.demo.DemoAccountPolicy;
import java.util.Locale;

@Service
public class PasswordResetService {

    private final AppUserRepository appUserRepository;
    private final PasswordResetTokenRepository passwordResetTokenRepository;
    private final PasswordEncoder passwordEncoder;

    private final SecureRandom secureRandom = new SecureRandom();
    private final EmailService emailService;
    public PasswordResetService(
            AppUserRepository appUserRepository,
            PasswordResetTokenRepository passwordResetTokenRepository,
            PasswordEncoder passwordEncoder,
            EmailService emailService
    ) {
        this.appUserRepository = appUserRepository;
        this.passwordResetTokenRepository = passwordResetTokenRepository;
        this.passwordEncoder = passwordEncoder;
        this.emailService = emailService;
    }

    @Transactional
    public ForgotPasswordResponse forgotPassword(ForgotPasswordRequest request) {

        String normalizedEmail = request.getEmail().trim().toLowerCase(
                Locale.ROOT
        );

        Optional<AppUser> optionalUser = appUserRepository.findByEmail(normalizedEmail);

        // Professional rule:
        // Return same message whether email exists or not.
        String message = "If the email exists, password reset instructions have been generated.";

        if (optionalUser.isEmpty()) {
            return new ForgotPasswordResponse(message, null);
        }

        AppUser user = optionalUser.get();

        /*
         * Preserve the same non-enumerating public response,
         * but never create or email a reset token for permanent
         * public-demo accounts.
         */
        if (DemoAccountPolicy
                .isDemoAccount(user)) {

            return new ForgotPasswordResponse(
                    message,
                    null
            );
        }

        // Remove old reset tokens for this user
        passwordResetTokenRepository.deleteByUser(user);

        String rawToken = generateSecureToken();
        String tokenHash = hashToken(rawToken);

        PasswordResetToken resetToken = new PasswordResetToken();
        resetToken.setUser(user);
        resetToken.setTokenHash(tokenHash);
        resetToken.setExpiresAt(LocalDateTime.now().plusMinutes(15));
        resetToken.setUsed(false);

        passwordResetTokenRepository.save(resetToken);

        emailService.sendPasswordResetEmail(
                user.getEmail(),
                user.getName(),
                rawToken
        );

    // Professional production-style response.
    // Token is sent by email, not returned in API response.
        return new ForgotPasswordResponse(message, null);
    }

    @Transactional
    public ResetPasswordResponse resetPassword(ResetPasswordRequest request) {

        String tokenHash = hashToken(request.getToken());

        PasswordResetToken resetToken = passwordResetTokenRepository.findByTokenHash(tokenHash)
                .orElseThrow(() -> new PasswordResetException("Invalid or expired reset token"));

        if (Boolean.TRUE.equals(resetToken.getUsed())) {
            throw new PasswordResetException("Invalid or expired reset token");
        }

        if (resetToken.getExpiresAt().isBefore(LocalDateTime.now())) {
            throw new PasswordResetException("Invalid or expired reset token");
        }

        if (!request.getNewPassword().equals(request.getConfirmNewPassword())) {
            throw new PasswordResetException("New password and confirm password do not match");
        }

        AppUser user = resetToken.getUser();

        /*
         * Defence in depth for any historical reset token that
         * may already reference a demo account.
         */
        if (DemoAccountPolicy
                .isDemoAccount(user)) {

            throw new PasswordResetException(
                    "Invalid or expired reset token"
            );
        }

        boolean sameAsOldPassword = passwordEncoder.matches(
                request.getNewPassword(),
                user.getPassword()
        );

        if (sameAsOldPassword) {
            throw new PasswordResetException("New password must be different from current password");
        }

        user.setPassword(passwordEncoder.encode(request.getNewPassword()));

        resetToken.setUsed(true);
        resetToken.setUsedAt(LocalDateTime.now());

        appUserRepository.save(user);
        passwordResetTokenRepository.save(resetToken);

        return new ResetPasswordResponse("Password reset successfully");
    }

    private String generateSecureToken() {
        byte[] randomBytes = new byte[32];
        secureRandom.nextBytes(randomBytes);

        return Base64.getUrlEncoder()
                .withoutPadding()
                .encodeToString(randomBytes);
    }

    private String hashToken(String rawToken) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(rawToken.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (Exception ex) {
            throw new PasswordResetException("Could not process reset token");
        }
    }
}