package com.ibrahim.inventory.auth.refresh;

import com.ibrahim.inventory.exception.RefreshTokenException;
import com.ibrahim.inventory.security.service.AuthenticationPolicyService;
import com.ibrahim.inventory.user.AppUser;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.HexFormat;
import java.util.List;

import com.ibrahim.inventory.security.demo.DemoAccountPolicy;

@Service
public class RefreshTokenService {

    private static final String INVALID_REFRESH_TOKEN_MESSAGE =
            "Invalid or expired refresh token";

    private final RefreshSessionRepository refreshSessionRepository;
    private final AuthenticationPolicyService authenticationPolicyService;

    private final SecureRandom secureRandom =
            new SecureRandom();

    @Value("${app.jwt.refresh-token-expiration:604800000}")
    private Long refreshTokenExpirationMilliseconds;

    public RefreshTokenService(
            RefreshSessionRepository refreshSessionRepository,
            AuthenticationPolicyService authenticationPolicyService
    ) {
        this.refreshSessionRepository =
                refreshSessionRepository;
        this.authenticationPolicyService =
                authenticationPolicyService;
    }

    /**
     * Creates a new refresh session after a successful login.
     */
    @Transactional
    public IssuedRefreshToken issueRefreshToken(
            AppUser user,
            String userAgent,
            String ipAddress
    ) {
        validateRefreshableUser(
                user
        );

        authenticationPolicyService
                .validateUserAndShop(user);

        LocalDateTime currentTime =
                LocalDateTime.now();

        String rawToken =
                generateSecureToken();

        String tokenHash =
                hashToken(rawToken);

        RefreshSession session =
                new RefreshSession();

        session.setUser(user);
        session.setTokenHash(tokenHash);
        session.setExpiresAt(
                currentTime.plusNanos(
                        refreshTokenExpirationMilliseconds
                                * 1_000_000
                )
        );
        session.setRevokedAt(null);
        session.setReplacedBySession(null);
        session.setLastUsedAt(null);
        session.setUserAgent(
                normalizeUserAgent(userAgent)
        );
        session.setIpAddress(
                normalizeIpAddress(ipAddress)
        );

        RefreshSession savedSession =
                refreshSessionRepository.save(session);

        return new IssuedRefreshToken(
                rawToken,
                savedSession,
                refreshTokenExpirationMilliseconds
        );
    }

    /**
     * Replaces an existing valid refresh token with a new one.
     * The old session becomes revoked and points to its replacement.
     */
    @Transactional
    public RotatedRefreshToken rotateRefreshToken(
            String rawRefreshToken,
            String userAgent,
            String ipAddress
    ) {
        RefreshSession currentSession =
                getSessionFromRawToken(rawRefreshToken);

        LocalDateTime currentTime =
                LocalDateTime.now();

        validateRefreshSession(
                currentSession,
                currentTime
        );

        AppUser user =
                currentSession.getUser();

        validateRefreshableUser(
                user
        );

        authenticationPolicyService
                .validateUserAndShop(user);

        String newRawToken =
                generateSecureToken();

        String newTokenHash =
                hashToken(newRawToken);

        RefreshSession replacementSession =
                new RefreshSession();

        replacementSession.setUser(user);
        replacementSession.setTokenHash(
                newTokenHash
        );
        replacementSession.setExpiresAt(
                currentTime.plusNanos(
                        refreshTokenExpirationMilliseconds
                                * 1_000_000
                )
        );
        replacementSession.setRevokedAt(null);
        replacementSession.setReplacedBySession(null);
        replacementSession.setLastUsedAt(null);
        replacementSession.setUserAgent(
                normalizeUserAgent(userAgent)
        );
        replacementSession.setIpAddress(
                normalizeIpAddress(ipAddress)
        );

        RefreshSession savedReplacement =
                refreshSessionRepository.save(
                        replacementSession
                );

        currentSession.setLastUsedAt(currentTime);
        currentSession.setRevokedAt(currentTime);
        currentSession.setReplacedBySession(
                savedReplacement
        );

        refreshSessionRepository.save(
                currentSession
        );

        return new RotatedRefreshToken(
                newRawToken,
                savedReplacement,
                user,
                refreshTokenExpirationMilliseconds
        );
    }

    /**
     * Revokes only the refresh session represented by the supplied token.
     */
    @Transactional
    public void revokeCurrentSession(
            String rawRefreshToken
    ) {
        if (rawRefreshToken == null
                || rawRefreshToken.isBlank()) {
            return;
        }

        String tokenHash =
                hashToken(rawRefreshToken);

        refreshSessionRepository
                .findByTokenHash(tokenHash)
                .ifPresent(session -> {

                    if (session.getRevokedAt() == null) {
                        session.setRevokedAt(
                                LocalDateTime.now()
                        );

                        refreshSessionRepository.save(
                                session
                        );
                    }
                });
    }

    /**
     * Revokes every currently non-revoked refresh session for one user.
     */
    @Transactional
    public void revokeAllSessions(
            AppUser user
    ) {
        List<RefreshSession> activeSessions =
                refreshSessionRepository
                        .findAllByUserAndRevokedAtIsNull(
                                user
                        );

        if (activeSessions.isEmpty()) {
            return;
        }

        LocalDateTime currentTime =
                LocalDateTime.now();

        for (RefreshSession session
                : activeSessions) {

            session.setRevokedAt(currentTime);
        }

        refreshSessionRepository.saveAll(
                activeSessions
        );
    }

    /**
     * Revokes every currently active refresh session
     * belonging to users under one Shop.
     *
     * Used when a Shop is suspended or closed.
     */
    @Transactional
    public void revokeAllSessionsByShop(
            Long shopId
    ) {
        List<RefreshSession> activeSessions =
                refreshSessionRepository
                        .findAllByUser_Shop_IdAndRevokedAtIsNull(
                                shopId
                        );

        if (activeSessions.isEmpty()) {
            return;
        }

        LocalDateTime currentTime =
                LocalDateTime.now();

        for (RefreshSession session : activeSessions) {
            session.setRevokedAt(currentTime);
        }

        refreshSessionRepository.saveAll(
                activeSessions
        );
    }

    /**
     * Returns a valid refresh session and its user.
     * This can later support logout or session inspection.
     */
    @Transactional(readOnly = true)
    public RefreshSession validateAndGetSession(
            String rawRefreshToken
    ) {
        RefreshSession session =
                getSessionFromRawToken(
                        rawRefreshToken
                );

        LocalDateTime currentTime =
                LocalDateTime.now();

        validateRefreshSession(
                session,
                currentTime
        );

        AppUser user =
                session.getUser();

        validateRefreshableUser(
                user
        );

        authenticationPolicyService
                .validateUserAndShop(
                        user
                );

        return session;
    }

    public long getRefreshTokenExpirationMilliseconds() {
        return refreshTokenExpirationMilliseconds;
    }

    /**
     * Permanent public-demo accounts are access-token-only.
     *
     * This also blocks rotation of any historical refresh
     * session that might exist because of earlier development
     * data or configuration.
     */
    private void validateRefreshableUser(
            AppUser user
    ) {
        if (user == null
                || DemoAccountPolicy
                .isDemoAccount(user)) {

            throw invalidRefreshToken();
        }
    }

    private RefreshSession getSessionFromRawToken(
            String rawRefreshToken
    ) {
        if (rawRefreshToken == null
                || rawRefreshToken.isBlank()) {

            throw invalidRefreshToken();
        }

        String tokenHash =
                hashToken(rawRefreshToken);

        return refreshSessionRepository
                .findByTokenHash(tokenHash)
                .orElseThrow(
                        this::invalidRefreshToken
                );
    }

    private void validateRefreshSession(
            RefreshSession session,
            LocalDateTime currentTime
    ) {
        if (session.getRevokedAt() != null) {
            throw invalidRefreshToken();
        }

        if (session.getExpiresAt() == null
                || !session.getExpiresAt()
                .isAfter(currentTime)) {

            throw invalidRefreshToken();
        }
    }

    private String generateSecureToken() {
        byte[] randomBytes =
                new byte[32];

        secureRandom.nextBytes(randomBytes);

        return Base64.getUrlEncoder()
                .withoutPadding()
                .encodeToString(randomBytes);
    }

    private String hashToken(
            String rawToken
    ) {
        try {
            MessageDigest digest =
                    MessageDigest.getInstance(
                            "SHA-256"
                    );

            byte[] hash =
                    digest.digest(
                            rawToken.getBytes(
                                    StandardCharsets.UTF_8
                            )
                    );

            return HexFormat.of()
                    .formatHex(hash);

        } catch (Exception exception) {
            throw new IllegalStateException(
                    "Could not process refresh token",
                    exception
            );
        }
    }

    private String normalizeUserAgent(
            String userAgent
    ) {
        if (userAgent == null
                || userAgent.isBlank()) {
            return null;
        }

        String normalized =
                userAgent.trim();

        if (normalized.length() <= 500) {
            return normalized;
        }

        return normalized.substring(0, 500);
    }

    private String normalizeIpAddress(
            String ipAddress
    ) {
        if (ipAddress == null
                || ipAddress.isBlank()) {
            return null;
        }

        String normalized =
                ipAddress.trim();

        if (normalized.length() <= 45) {
            return normalized;
        }

        return normalized.substring(0, 45);
    }

    private RefreshTokenException
    invalidRefreshToken() {

        return new RefreshTokenException(
                INVALID_REFRESH_TOKEN_MESSAGE
        );
    }

    public record IssuedRefreshToken(
            String rawToken,
            RefreshSession session,
            long expiresInMilliseconds
    ) {
    }

    public record RotatedRefreshToken(
            String rawToken,
            RefreshSession session,
            AppUser user,
            long expiresInMilliseconds
    ) {
    }
}